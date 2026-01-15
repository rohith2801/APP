from fastapi import FastAPI, APIRouter, HTTPException, Depends, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials
from dotenv import load_dotenv
from starlette.middleware.cors import CORSMiddleware
import os
import logging
from pathlib import Path
from pydantic import BaseModel, Field, ConfigDict, EmailStr
from typing import List, Optional, Dict, Any
import uuid
from datetime import datetime, timezone, timedelta
from passlib.context import CryptContext
from jose import jwt, JWTError
from fastapi.responses import StreamingResponse
import io
from reportlab.lib.pagesizes import letter, A4
from reportlab.lib import colors
from reportlab.platypus import SimpleDocTemplate, Table, TableStyle, Paragraph, Spacer
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib.units import inch
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment
from db_interface import get_database

ROOT_DIR = Path(__file__).parent
load_dotenv(ROOT_DIR / '.env')

# Initialize database abstraction (supports mongo or mysql via DB_TYPE env var)
db_adapter = get_database()
db = None  # Will be set to db_adapter after app startup

# Security
pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")
security = HTTPBearer()
SECRET_KEY = os.environ.get('SECRET_KEY', 'your-secret-key-change-in-production-min-32-chars-long')
ALGORITHM = "HS256"
ACCESS_TOKEN_EXPIRE_MINUTES = 1440  # 24 hours

# Create the main app
app = FastAPI()
api_router = APIRouter(prefix="/api")

# ================ MODELS ================

class User(BaseModel):
    model_config = ConfigDict(extra="ignore")
    id: str = Field(default_factory=lambda: str(uuid.uuid4()))
    email: EmailStr
    full_name: str
    role: str  # super_admin or admin
    assigned_projects: List[str] = []  # project IDs for admins
    status: str = "active"  # active or inactive
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))

class UserCreate(BaseModel):
    email: EmailStr
    full_name: str
    password: str
    role: str
    assigned_projects: List[str] = []

class UserUpdate(BaseModel):
    full_name: Optional[str] = None
    role: Optional[str] = None
    assigned_projects: Optional[List[str]] = None
    status: Optional[str] = None

class UserLogin(BaseModel):
    email: EmailStr
    password: str

class Token(BaseModel):
    access_token: str
    token_type: str
    user: Dict[str, Any]

class Project(BaseModel):
    model_config = ConfigDict(extra="ignore")
    id: str = Field(default_factory=lambda: str(uuid.uuid4()))
    name: str
    description: str = ""
    created_by: str  # user id
    status: str = "active"
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))

class ProjectCreate(BaseModel):
    name: str
    description: str = ""

class ProjectUpdate(BaseModel):
    name: Optional[str] = None
    description: Optional[str] = None
    status: Optional[str] = None

class Employee(BaseModel):
    model_config = ConfigDict(extra="ignore")
    id: str = Field(default_factory=lambda: str(uuid.uuid4()))
    project_id: str
    name: str
    email: EmailStr
    phone: str = ""
    department: str = ""
    position: str = ""
    status: str = "active"
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))

class EmployeeCreate(BaseModel):
    project_id: str
    name: str
    email: EmailStr
    phone: str = ""
    department: str = ""
    position: str = ""

class EmployeeUpdate(BaseModel):
    name: Optional[str] = None
    email: Optional[EmailStr] = None
    phone: Optional[str] = None
    department: Optional[str] = None
    position: Optional[str] = None
    status: Optional[str] = None

class AttendanceRecord(BaseModel):
    date: str  # YYYY-MM-DD
    status: str  # present, absent, leave, holiday
    notes: str = ""

class Attendance(BaseModel):
    model_config = ConfigDict(extra="ignore")
    id: str = Field(default_factory=lambda: str(uuid.uuid4()))
    employee_id: str
    project_id: str
    month: int  # 1-12
    year: int
    records: Dict[str, Dict[str, str]] = {}  # {"01": {"status": "present", "notes": ""}, ...}
    created_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
    updated_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))

class AttendanceUpdate(BaseModel):
    records: Dict[str, Dict[str, str]]

class DashboardStats(BaseModel):
    total_projects: int
    total_employees: int
    total_admins: int
    attendance_summary: Dict[str, int]

# ================ AUTH HELPERS ================

def verify_password(plain_password, hashed_password):
    return pwd_context.verify(plain_password, hashed_password)

def get_password_hash(password):
    return pwd_context.hash(password)

def create_access_token(data: dict):
    to_encode = data.copy()
    expire = datetime.now(timezone.utc) + timedelta(minutes=ACCESS_TOKEN_EXPIRE_MINUTES)
    to_encode.update({"exp": expire})
    encoded_jwt = jwt.encode(to_encode, SECRET_KEY, algorithm=ALGORITHM)
    return encoded_jwt

async def get_current_user(credentials: HTTPAuthorizationCredentials = Depends(security)):
    credentials_exception = HTTPException(
        status_code=status.HTTP_401_UNAUTHORIZED,
        detail="Could not validate credentials",
        headers={"WWW-Authenticate": "Bearer"},
    )
    try:
        token = credentials.credentials
        payload = jwt.decode(token, SECRET_KEY, algorithms=[ALGORITHM])
        user_id: str = payload.get("sub")
        if user_id is None:
            raise credentials_exception
    except JWTError:
        raise credentials_exception
    
    user = await db.find_one("users", {"id": user_id})
    if user is None:
        raise credentials_exception
    user.pop("password", None)
    return user

def require_role(allowed_roles: List[str]):
    async def role_checker(current_user: dict = Depends(get_current_user)):
        if current_user["role"] not in allowed_roles:
            raise HTTPException(status_code=403, detail="Insufficient permissions")
        return current_user
    return role_checker

# ================ AUTH ROUTES ================

@api_router.post("/auth/register", response_model=User)
async def register(user_data: UserCreate):
    # Check if user exists
    existing = await db.find_one("users", {"email": user_data.email})
    if existing:
        raise HTTPException(status_code=400, detail="Email already registered")
    
    # Hash password
    hashed_password = get_password_hash(user_data.password)
    
    # Create user
    user_dict = user_data.model_dump()
    user_dict.pop("password")
    user_obj = User(**user_dict)
    
    doc = user_obj.model_dump()
    doc['created_at'] = doc['created_at'].isoformat()
    doc['password'] = hashed_password
    
    await db.insert_one("users", doc)
    return user_obj

@api_router.post("/auth/login", response_model=Token)
async def login(credentials: UserLogin):
    user = await db.find_one("users", {"email": credentials.email})
    if not user or not verify_password(credentials.password, user["password"]):
        raise HTTPException(status_code=401, detail="Invalid credentials")
    
    if user.get("status") != "active":
        raise HTTPException(status_code=403, detail="Account is inactive")
    
    access_token = create_access_token(data={"sub": user["id"]})
    user.pop("password")
    
    return {
        "access_token": access_token,
        "token_type": "bearer",
        "user": user
    }

@api_router.get("/auth/me")
async def get_me(current_user: dict = Depends(get_current_user)):
    return current_user

# ================ USER ROUTES (Super Admin only) ================

@api_router.get("/users", response_model=List[User])
async def get_users(current_user: dict = Depends(require_role(["super_admin"]))):
    users = await db.find("users", {})
    for user in users:
        user.pop("password", None)
        if isinstance(user.get('created_at'), str):
            user['created_at'] = datetime.fromisoformat(user['created_at'])
    return users

@api_router.post("/users", response_model=User)
async def create_user(user_data: UserCreate, current_user: dict = Depends(require_role(["super_admin"]))):
    existing = await db.find_one("users", {"email": user_data.email})
    if existing:
        raise HTTPException(status_code=400, detail="Email already registered")
    
    hashed_password = get_password_hash(user_data.password)
    user_dict = user_data.model_dump()
    user_dict.pop("password")
    user_obj = User(**user_dict)
    
    doc = user_obj.model_dump()
    doc['created_at'] = doc['created_at'].isoformat()
    doc['password'] = hashed_password
    
    await db.insert_one("users", doc)
    return user_obj

@api_router.put("/users/{user_id}", response_model=User)
async def update_user(user_id: str, user_data: UserUpdate, current_user: dict = Depends(require_role(["super_admin"]))):
    update_dict = {k: v for k, v in user_data.model_dump().items() if v is not None}
    if not update_dict:
        raise HTTPException(status_code=400, detail="No fields to update")
    
    modified_count = await db.update_one("users", {"id": user_id}, update_dict)
    if modified_count == 0:
        raise HTTPException(status_code=404, detail="User not found")
    
    user = await db.find_one("users", {"id": user_id})
    user.pop("password", None)
    if isinstance(user.get('created_at'), str):
        user['created_at'] = datetime.fromisoformat(user['created_at'])
    return user

@api_router.delete("/users/{user_id}")
async def delete_user(user_id: str, current_user: dict = Depends(require_role(["super_admin"]))):
    deleted_count = await db.delete_one("users", {"id": user_id})
    if deleted_count == 0:
        raise HTTPException(status_code=404, detail="User not found")
    return {"message": "User deleted successfully"}

# ================ PROJECT ROUTES ================

@api_router.get("/projects", response_model=List[Project])
async def get_projects(current_user: dict = Depends(get_current_user)):
    if current_user["role"] == "super_admin":
        projects = await db.find("projects", {})
    else:
        project_ids = current_user.get("assigned_projects", [])
        projects = await db.find("projects", {"id": {"$in": project_ids}})

    for project in projects:
        if isinstance(project.get('created_at'), str):
            project['created_at'] = datetime.fromisoformat(project['created_at'])
    return projects

@api_router.post("/projects", response_model=Project)
async def create_project(project_data: ProjectCreate, current_user: dict = Depends(require_role(["super_admin"]))):
    project_obj = Project(**project_data.model_dump(), created_by=current_user["id"])
    doc = project_obj.model_dump()
    doc['created_at'] = doc['created_at'].isoformat()
    await db.insert_one("projects", doc)
    return project_obj

@api_router.put("/projects/{project_id}", response_model=Project)
async def update_project(project_id: str, project_data: ProjectUpdate, current_user: dict = Depends(require_role(["super_admin"]))):
    update_dict = {k: v for k, v in project_data.model_dump().items() if v is not None}
    if not update_dict:
        raise HTTPException(status_code=400, detail="No fields to update")
    
    modified_count = await db.update_one("projects", {"id": project_id}, update_dict)
    if modified_count == 0:
        raise HTTPException(status_code=404, detail="Project not found")
    
    project = await db.find_one("projects", {"id": project_id})
    if isinstance(project.get('created_at'), str):
        project['created_at'] = datetime.fromisoformat(project['created_at'])
    return project

@api_router.delete("/projects/{project_id}")
async def delete_project(project_id: str, current_user: dict = Depends(require_role(["super_admin"]))):
    deleted_count = await db.delete_one("projects", {"id": project_id})
    if deleted_count == 0:
        raise HTTPException(status_code=404, detail="Project not found")
    
    # Also delete related employees and attendance
    await db.delete_many("employees", {"project_id": project_id})
    await db.delete_many("attendance", {"project_id": project_id})

    return {"message": "Project deleted successfully"}

# ================ EMPLOYEE ROUTES ================

@api_router.get("/employees", response_model=List[Employee])
async def get_employees(project_id: Optional[str] = None, current_user: dict = Depends(get_current_user)):
    query = {}
    if project_id:
        query["project_id"] = project_id
    
    # Check permissions
    if current_user["role"] == "admin":
        allowed_projects = current_user.get("assigned_projects", [])
        if project_id and project_id not in allowed_projects:
            raise HTTPException(status_code=403, detail="Access denied to this project")
        if not project_id:
            query["project_id"] = {"$in": allowed_projects}
    
    employees = await db.find("employees", query)
    for emp in employees:
        if isinstance(emp.get('created_at'), str):
            emp['created_at'] = datetime.fromisoformat(emp['created_at'])
    return employees

@api_router.post("/employees", response_model=Employee)
async def create_employee(employee_data: EmployeeCreate, current_user: dict = Depends(get_current_user)):
    # Check permissions
    if current_user["role"] == "admin":
        if employee_data.project_id not in current_user.get("assigned_projects", []):
            raise HTTPException(status_code=403, detail="Access denied to this project")
    
    # Verify project exists
    project = await db.find_one("projects", {"id": employee_data.project_id})
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    
    employee_obj = Employee(**employee_data.model_dump())
    doc = employee_obj.model_dump()
    doc['created_at'] = doc['created_at'].isoformat()
    await db.insert_one("employees", doc)
    return employee_obj

@api_router.put("/employees/{employee_id}", response_model=Employee)
async def update_employee(employee_id: str, employee_data: EmployeeUpdate, current_user: dict = Depends(get_current_user)):
    # Get employee to check project
    employee = await db.find_one("employees", {"id": employee_id})
    if not employee:
        raise HTTPException(status_code=404, detail="Employee not found")
    
    # Check permissions
    if current_user["role"] == "admin":
        if employee["project_id"] not in current_user.get("assigned_projects", []):
            raise HTTPException(status_code=403, detail="Access denied to this project")
    
    update_dict = {k: v for k, v in employee_data.model_dump().items() if v is not None}
    if not update_dict:
        raise HTTPException(status_code=400, detail="No fields to update")
    
    await db.update_one("employees", {"id": employee_id}, update_dict)
    employee = await db.find_one("employees", {"id": employee_id})
    if isinstance(employee.get('created_at'), str):
        employee['created_at'] = datetime.fromisoformat(employee['created_at'])
    return employee

@api_router.delete("/employees/{employee_id}")
async def delete_employee(employee_id: str, current_user: dict = Depends(get_current_user)):
    employee = await db.find_one("employees", {"id": employee_id})
    if not employee:
        raise HTTPException(status_code=404, detail="Employee not found")
    
    # Check permissions
    if current_user["role"] == "admin":
        if employee["project_id"] not in current_user.get("assigned_projects", []):
            raise HTTPException(status_code=403, detail="Access denied to this project")
    
    await db.delete_one("employees", {"id": employee_id})
    await db.delete_many("attendance", {"employee_id": employee_id})
    return {"message": "Employee deleted successfully"}

# ================ ATTENDANCE ROUTES ================

@api_router.get("/attendance")
async def get_attendance(
    employee_id: Optional[str] = None,
    project_id: Optional[str] = None,
    month: Optional[int] = None,
    year: Optional[int] = None,
    current_user: dict = Depends(get_current_user)
):
    query = {}
    if employee_id:
        query["employee_id"] = employee_id
    if project_id:
        query["project_id"] = project_id
    if month:
        query["month"] = month
    if year:
        query["year"] = year
    
    # Check permissions
    if current_user["role"] == "admin":
        allowed_projects = current_user.get("assigned_projects", [])
        if project_id and project_id not in allowed_projects:
            raise HTTPException(status_code=403, detail="Access denied to this project")
        if not project_id:
            query["project_id"] = {"$in": allowed_projects}
    
    attendance = await db.find("attendance", query)
    for att in attendance:
        if isinstance(att.get('created_at'), str):
            att['created_at'] = datetime.fromisoformat(att['created_at'])
        if isinstance(att.get('updated_at'), str):
            att['updated_at'] = datetime.fromisoformat(att['updated_at'])
    return attendance

@api_router.post("/attendance")
async def create_or_update_attendance(
    employee_id: str,
    project_id: str,
    month: int,
    year: int,
    attendance_data: AttendanceUpdate,
    current_user: dict = Depends(get_current_user)
):
    # Check permissions
    if current_user["role"] == "admin":
        if project_id not in current_user.get("assigned_projects", []):
            raise HTTPException(status_code=403, detail="Access denied to this project")
    
    # Check if attendance record exists
    existing = await db.find_one("attendance", {
        "employee_id": employee_id,
        "project_id": project_id,
        "month": month,
        "year": year
    })
    
    if existing:
        # Update existing
        await db.update_one(
            "attendance",
            {"id": existing["id"]},
            {
                "records": attendance_data.records,
                "updated_at": datetime.now(timezone.utc).isoformat()
            }
        )
        updated = await db.find_one("attendance", {"id": existing["id"]})
        if isinstance(updated.get('created_at'), str):
            updated['created_at'] = datetime.fromisoformat(updated['created_at'])
        if isinstance(updated.get('updated_at'), str):
            updated['updated_at'] = datetime.fromisoformat(updated['updated_at'])
        return updated
    else:
        # Create new
        attendance_obj = Attendance(
            employee_id=employee_id,
            project_id=project_id,
            month=month,
            year=year,
            records=attendance_data.records
        )
        doc = attendance_obj.model_dump()
        doc['created_at'] = doc['created_at'].isoformat()
        doc['updated_at'] = doc['updated_at'].isoformat()
        await db.insert_one("attendance", doc)
        return attendance_obj

# ================ DASHBOARD ROUTES ================

@api_router.get("/dashboard/stats", response_model=DashboardStats)
async def get_dashboard_stats(current_user: dict = Depends(get_current_user)):
    if current_user["role"] == "super_admin":
        total_projects = await db.count_documents("projects", {"status": "active"})
        total_employees = await db.count_documents("employees", {"status": "active"})
        total_admins = await db.count_documents("users", {"role": "admin", "status": "active"})

        # Get current month attendance summary
        now = datetime.now(timezone.utc)
        attendance_records = await db.find("attendance", {
            "month": now.month,
            "year": now.year
        })
    else:
        allowed_projects = current_user.get("assigned_projects", [])
        total_projects = len(allowed_projects)
        total_employees = await db.count_documents("employees", {
            "project_id": {"$in": allowed_projects},
            "status": "active"
        })
        total_admins = 0
        
        now = datetime.now(timezone.utc)
        attendance_records = await db.find("attendance", {
            "project_id": {"$in": allowed_projects},
            "month": now.month,
            "year": now.year
        })

    # Calculate attendance summary
    attendance_summary = {"present": 0, "absent": 0, "leave": 0, "holiday": 0}
    for record in attendance_records:
        for day_data in record.get("records", {}).values():
            status = day_data.get("status", "")
            if status in attendance_summary:
                attendance_summary[status] += 1
    
    return {
        "total_projects": total_projects,
        "total_employees": total_employees,
        "total_admins": total_admins,
        "attendance_summary": attendance_summary
    }

# ================ REPORT ROUTES ================

@api_router.get("/reports/export")
async def export_report(
    format: str = "pdf",
    project_id: Optional[str] = None,
    month: Optional[int] = None,
    year: Optional[int] = None,
    current_user: dict = Depends(get_current_user)
):
    # Check permissions
    if current_user["role"] == "admin":
        if project_id and project_id not in current_user.get("assigned_projects", []):
            raise HTTPException(status_code=403, detail="Access denied to this project")
    
    # Build query
    query = {}
    if project_id:
        query["project_id"] = project_id
    if month:
        query["month"] = month
    if year:
        query["year"] = year
    
    # Get data
    attendance_records = await db.find("attendance", query)

    # Get employee and project details
    employee_ids = list(set([r["employee_id"] for r in attendance_records]))
    employees = await db.find("employees", {"id": {"$in": employee_ids}}) if employee_ids else []
    employee_map = {e["id"]: e for e in employees}
    
    project_ids = list(set([r["project_id"] for r in attendance_records]))
    projects = await db.find("projects", {"id": {"$in": project_ids}}) if project_ids else []
    project_map = {p["id"]: p for p in projects}
    
    if format == "pdf":
        return generate_pdf_report(attendance_records, employee_map, project_map)
    else:
        return generate_excel_report(attendance_records, employee_map, project_map)

def generate_pdf_report(attendance_records, employee_map, project_map):
    buffer = io.BytesIO()
    doc = SimpleDocTemplate(buffer, pagesize=A4)
    elements = []
    styles = getSampleStyleSheet()
    
    # Title
    title_style = ParagraphStyle(
        'CustomTitle',
        parent=styles['Heading1'],
        fontSize=24,
        textColor=colors.HexColor('#2563eb'),
        spaceAfter=30,
    )
    elements.append(Paragraph("Attendance Report", title_style))
    elements.append(Spacer(1, 0.2*inch))
    
    # Prepare table data
    table_data = [["Employee", "Project", "Month/Year", "Present", "Absent", "Leave"]]
    
    for record in attendance_records:
        employee = employee_map.get(record["employee_id"], {})
        project = project_map.get(record["project_id"], {})
        
        # Count statuses
        status_count = {"present": 0, "absent": 0, "leave": 0}
        for day_data in record.get("records", {}).values():
            status = day_data.get("status", "")
            if status in status_count:
                status_count[status] += 1
        
        table_data.append([
            employee.get("name", "N/A"),
            project.get("name", "N/A"),
            f"{record['month']}/{record['year']}",
            str(status_count["present"]),
            str(status_count["absent"]),
            str(status_count["leave"])
        ])
    
    # Create table
    table = Table(table_data, colWidths=[2*inch, 1.5*inch, 1*inch, 0.8*inch, 0.8*inch, 0.8*inch])
    table.setStyle(TableStyle([
        ('BACKGROUND', (0, 0), (-1, 0), colors.HexColor('#2563eb')),
        ('TEXTCOLOR', (0, 0), (-1, 0), colors.whitesmoke),
        ('ALIGN', (0, 0), (-1, -1), 'CENTER'),
        ('FONTNAME', (0, 0), (-1, 0), 'Helvetica-Bold'),
        ('FONTSIZE', (0, 0), (-1, 0), 12),
        ('BOTTOMPADDING', (0, 0), (-1, 0), 12),
        ('BACKGROUND', (0, 1), (-1, -1), colors.beige),
        ('GRID', (0, 0), (-1, -1), 1, colors.black)
    ]))
    
    elements.append(table)
    doc.build(elements)
    
    buffer.seek(0)
    return StreamingResponse(
        buffer,
        media_type="application/pdf",
        headers={"Content-Disposition": "attachment; filename=attendance_report.pdf"}
    )

def generate_excel_report(attendance_records, employee_map, project_map):
    wb = Workbook()
    ws = wb.active
    ws.title = "Attendance Report"
    
    # Header styling
    header_fill = PatternFill(start_color="2563eb", end_color="2563eb", fill_type="solid")
    header_font = Font(color="FFFFFF", bold=True)
    
    # Headers
    headers = ["Employee", "Project", "Month/Year", "Present", "Absent", "Leave"]
    for col, header in enumerate(headers, start=1):
        cell = ws.cell(row=1, column=col, value=header)
        cell.fill = header_fill
        cell.font = header_font
        cell.alignment = Alignment(horizontal="center")
    
    # Data
    row = 2
    for record in attendance_records:
        employee = employee_map.get(record["employee_id"], {})
        project = project_map.get(record["project_id"], {})
        
        status_count = {"present": 0, "absent": 0, "leave": 0}
        for day_data in record.get("records", {}).values():
            status = day_data.get("status", "")
            if status in status_count:
                status_count[status] += 1
        
        ws.cell(row=row, column=1, value=employee.get("name", "N/A"))
        ws.cell(row=row, column=2, value=project.get("name", "N/A"))
        ws.cell(row=row, column=3, value=f"{record['month']}/{record['year']}")
        ws.cell(row=row, column=4, value=status_count["present"])
        ws.cell(row=row, column=5, value=status_count["absent"])
        ws.cell(row=row, column=6, value=status_count["leave"])
        row += 1
    
    # Auto-adjust column widths
    for col in ws.columns:
        max_length = 0
        column = col[0].column_letter
        for cell in col:
            if cell.value:
                max_length = max(max_length, len(str(cell.value)))
        adjusted_width = (max_length + 2)
        ws.column_dimensions[column].width = adjusted_width
    
    buffer = io.BytesIO()
    wb.save(buffer)
    buffer.seek(0)
    
    return StreamingResponse(
        buffer,
        media_type="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        headers={"Content-Disposition": "attachment; filename=attendance_report.xlsx"}
    )

# Include router
app.include_router(api_router)

app.add_middleware(
    CORSMiddleware,
    allow_credentials=True,
    allow_origins=os.environ.get('CORS_ORIGINS', '*').split(','),
    allow_methods=["*"],
    allow_headers=["*"],
)

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s'
)
logger = logging.getLogger(__name__)

@app.on_event("startup")
async def startup_db_client():
    global db
    await db_adapter.connect()
    db = db_adapter
    logger.info(f"Database initialized with DB_TYPE={os.environ.get('DB_TYPE', 'mongo')}")

@app.on_event("shutdown")
async def shutdown_db_client():
    await db_adapter.disconnect()
