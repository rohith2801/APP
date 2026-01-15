import asyncio
import sys
from pathlib import Path
sys.path.append(str(Path(__file__).parent.parent))

from passlib.context import CryptContext
import os
from dotenv import load_dotenv
from datetime import datetime, timezone
import uuid
from db_interface import get_database

# Load environment variables
ROOT_DIR = Path(__file__).parent
load_dotenv(ROOT_DIR / '.env')

pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")

async def seed_database():
    # Get database instance
    db = get_database()
    await db.connect()

    # Clear existing data
    print("Clearing existing data...")
    await db.delete_many("users", {})
    await db.delete_many("projects", {})
    await db.delete_many("employees", {})
    await db.delete_many("attendance", {})

    # Create users
    print("Creating users...")
    superadmin_id = str(uuid.uuid4())
    admin_id = str(uuid.uuid4())
    
    users = [
        {
            "id": superadmin_id,
            "email": "superadmin@test.com",
            "full_name": "Super Admin",
            "password": pwd_context.hash("password123"),
            "role": "super_admin",
            "assigned_projects": [],
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": admin_id,
            "email": "admin@test.com",
            "full_name": "John Admin",
            "password": pwd_context.hash("password123"),
            "role": "admin",
            "assigned_projects": [],  # Will be updated after projects are created
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        }
    ]
    
    await db.insert_many("users", users)
    print(f"Created {len(users)} users")
    
    # Create projects
    print("Creating projects...")
    project1_id = str(uuid.uuid4())
    project2_id = str(uuid.uuid4())
    project3_id = str(uuid.uuid4())
    
    projects = [
        {
            "id": project1_id,
            "name": "Website Redesign",
            "description": "Complete redesign of company website with modern UI/UX",
            "created_by": superadmin_id,
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": project2_id,
            "name": "Mobile App Development",
            "description": "Native mobile app for iOS and Android platforms",
            "created_by": superadmin_id,
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": project3_id,
            "name": "Data Analytics Platform",
            "description": "Business intelligence and analytics dashboard",
            "created_by": superadmin_id,
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        }
    ]
    
    await db.insert_many("projects", projects)
    print(f"Created {len(projects)} projects")
    
    # Update admin user with assigned projects
    await db.update_one(
        "users",
        {"id": admin_id},
        {"assigned_projects": [project1_id, project2_id]}
    )
    print("Assigned projects to admin user")
    
    # Create employees
    print("Creating employees...")
    employees = [
        # Website Redesign Project
        {
            "id": str(uuid.uuid4()),
            "project_id": project1_id,
            "name": "Sarah Johnson",
            "email": "sarah.johnson@example.com",
            "phone": "+1-555-0101",
            "department": "Design",
            "position": "UI/UX Designer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": str(uuid.uuid4()),
            "project_id": project1_id,
            "name": "Michael Chen",
            "email": "michael.chen@example.com",
            "phone": "+1-555-0102",
            "department": "Development",
            "position": "Frontend Developer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": str(uuid.uuid4()),
            "project_id": project1_id,
            "name": "Emily Davis",
            "email": "emily.davis@example.com",
            "phone": "+1-555-0103",
            "department": "Development",
            "position": "Backend Developer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        # Mobile App Development Project
        {
            "id": str(uuid.uuid4()),
            "project_id": project2_id,
            "name": "David Martinez",
            "email": "david.martinez@example.com",
            "phone": "+1-555-0104",
            "department": "Development",
            "position": "Mobile Developer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": str(uuid.uuid4()),
            "project_id": project2_id,
            "name": "Lisa Anderson",
            "email": "lisa.anderson@example.com",
            "phone": "+1-555-0105",
            "department": "QA",
            "position": "QA Engineer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        # Data Analytics Platform Project
        {
            "id": str(uuid.uuid4()),
            "project_id": project3_id,
            "name": "Robert Taylor",
            "email": "robert.taylor@example.com",
            "phone": "+1-555-0106",
            "department": "Data Science",
            "position": "Data Analyst",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
        {
            "id": str(uuid.uuid4()),
            "project_id": project3_id,
            "name": "Jennifer Wilson",
            "email": "jennifer.wilson@example.com",
            "phone": "+1-555-0107",
            "department": "Development",
            "position": "Full Stack Developer",
            "status": "active",
            "created_at": datetime.now(timezone.utc).isoformat()
        },
    ]
    
    await db.insert_many("employees", employees)
    print(f"Created {len(employees)} employees")
    
    # Create sample attendance for current month
    print("Creating sample attendance records...")
    current_date = datetime.now(timezone.utc)
    current_month = current_date.month
    current_year = current_date.year
    
    # Sample attendance for the first 15 days
    sample_records = {}
    for day in range(1, 16):
        day_str = str(day).zfill(2)
        # Alternate between present and leave for demo purposes
        status = "present" if day % 3 != 0 else "leave" if day % 5 == 0 else "present"
        sample_records[day_str] = {"status": status, "notes": ""}
    
    attendance_records = []
    for employee in employees[:5]:  # Create attendance for first 5 employees
        attendance_records.append({
            "id": str(uuid.uuid4()),
            "employee_id": employee["id"],
            "project_id": employee["project_id"],
            "month": current_month,
            "year": current_year,
            "records": sample_records.copy(),
            "created_at": datetime.now(timezone.utc).isoformat(),
            "updated_at": datetime.now(timezone.utc).isoformat()
        })
    
    if attendance_records:
        await db.insert_many("attendance", attendance_records)
        print(f"Created {len(attendance_records)} attendance records")
    
    await db.disconnect()
    print("\nDatabase seeded successfully!")
    print("\nLogin credentials:")
    print("Super Admin: superadmin@test.com / password123")
    print("Admin: admin@test.com / password123")

if __name__ == "__main__":
    asyncio.run(seed_database())
