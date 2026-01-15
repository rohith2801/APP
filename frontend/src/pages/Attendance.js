import React, { useState, useEffect } from 'react';
import { DashboardLayout } from '../components/DashboardLayout';
import { useAuth } from '../contexts/AuthContext';
import { createApiClient } from '../utils/api';
import { Button } from '../components/ui/button';
import { Label } from '../components/ui/label';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/card';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../components/ui/select';
import { Badge } from '../components/ui/badge';
import { Save, Calendar as CalendarIcon } from 'lucide-react';
import { toast } from 'sonner';

const MONTHS = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December'
];

const ATTENDANCE_STATUS = [
  { value: 'present', label: 'Present', color: 'bg-green-500' },
  { value: 'absent', label: 'Absent', color: 'bg-red-500' },
  { value: 'leave', label: 'Leave', color: 'bg-yellow-500' },
  { value: 'holiday', label: 'Holiday', color: 'bg-blue-500' },
];

const Attendance = () => {
  const { token } = useAuth();
  const [projects, setProjects] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [selectedProject, setSelectedProject] = useState('');
  const [selectedEmployee, setSelectedEmployee] = useState('');
  const [selectedMonth, setSelectedMonth] = useState(new Date().getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState(new Date().getFullYear());
  const [attendance, setAttendance] = useState({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    fetchProjects();
  }, []);

  useEffect(() => {
    if (selectedProject) {
      fetchEmployees();
    }
  }, [selectedProject]);

  useEffect(() => {
    if (selectedEmployee) {
      fetchAttendance();
    }
  }, [selectedEmployee, selectedMonth, selectedYear]);

  const fetchProjects = async () => {
    try {
      const api = createApiClient(token);
      const response = await api.get('/projects');
      setProjects(response.data);
      if (response.data.length > 0) {
        setSelectedProject(response.data[0].id);
      }
    } catch (error) {
      toast.error('Failed to fetch projects');
    }
  };

  const fetchEmployees = async () => {
    try {
      const api = createApiClient(token);
      const response = await api.get('/employees', {
        params: { project_id: selectedProject }
      });
      setEmployees(response.data);
      if (response.data.length > 0) {
        setSelectedEmployee(response.data[0].id);
      }
    } catch (error) {
      toast.error('Failed to fetch employees');
    }
  };

  const fetchAttendance = async () => {
    setLoading(true);
    try {
      const api = createApiClient(token);
      const response = await api.get('/attendance', {
        params: {
          employee_id: selectedEmployee,
          month: selectedMonth,
          year: selectedYear
        }
      });
      
      if (response.data.length > 0) {
        setAttendance(response.data[0].records || {});
      } else {
        setAttendance({});
      }
    } catch (error) {
      toast.error('Failed to fetch attendance');
    } finally {
      setLoading(false);
    }
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      const api = createApiClient(token);
      await api.post('/attendance', {
        records: attendance
      }, {
        params: {
          employee_id: selectedEmployee,
          project_id: selectedProject,
          month: selectedMonth,
          year: selectedYear
        }
      });
      toast.success('Attendance saved successfully');
    } catch (error) {
      toast.error('Failed to save attendance');
    } finally {
      setSaving(false);
    }
  };

  const updateAttendance = (day, status) => {
    setAttendance(prev => ({
      ...prev,
      [day]: { status, notes: prev[day]?.notes || '' }
    }));
  };

  const getDaysInMonth = () => {
    return new Date(selectedYear, selectedMonth, 0).getDate();
  };

  const getStatusColor = (status) => {
    const statusConfig = ATTENDANCE_STATUS.find(s => s.value === status);
    return statusConfig?.color || 'bg-gray-300';
  };

  const daysInMonth = getDaysInMonth();
  const days = Array.from({ length: daysInMonth }, (_, i) => {
    const day = (i + 1).toString().padStart(2, '0');
    return day;
  });

  const selectedEmployeeName = employees.find(e => e.id === selectedEmployee)?.name || '';

  return (
    <DashboardLayout>
      <div className="space-y-6" data-testid="attendance-page">
        <div className="flex justify-between items-center">
          <div>
            <h1 className="text-4xl font-bold text-foreground">Attendance Management</h1>
            <p className="text-muted-foreground mt-2">Mark and manage employee attendance</p>
          </div>
          <Button
            onClick={handleSave}
            disabled={saving || !selectedEmployee}
            data-testid="save-attendance-button"
          >
            <Save size={18} className="mr-2" />
            {saving ? 'Saving...' : 'Save Attendance'}
          </Button>
        </div>

        <Card>
          <CardHeader>
            <CardTitle>Select Filters</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
              <div className="space-y-2">
                <Label>Project</Label>
                <Select value={selectedProject} onValueChange={setSelectedProject}>
                  <SelectTrigger data-testid="attendance-project-select">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {projects.map(project => (
                      <SelectItem key={project.id} value={project.id}>
                        {project.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Employee</Label>
                <Select value={selectedEmployee} onValueChange={setSelectedEmployee}>
                  <SelectTrigger data-testid="attendance-employee-select">
                    <SelectValue placeholder="Select employee" />
                  </SelectTrigger>
                  <SelectContent>
                    {employees.map(employee => (
                      <SelectItem key={employee.id} value={employee.id}>
                        {employee.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Month</Label>
                <Select value={selectedMonth.toString()} onValueChange={(v) => setSelectedMonth(parseInt(v))}>
                  <SelectTrigger data-testid="attendance-month-select">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {MONTHS.map((month, index) => (
                      <SelectItem key={index} value={(index + 1).toString()}>
                        {month}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
              <div className="space-y-2">
                <Label>Year</Label>
                <Select value={selectedYear.toString()} onValueChange={(v) => setSelectedYear(parseInt(v))}>
                  <SelectTrigger data-testid="attendance-year-select">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {[2023, 2024, 2025, 2026].map(year => (
                      <SelectItem key={year} value={year.toString()}>
                        {year}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>
            </div>
          </CardContent>
        </Card>

        {selectedEmployee && (
          <Card>
            <CardHeader>
              <CardTitle>
                {selectedEmployeeName} - {MONTHS[selectedMonth - 1]} {selectedYear}
              </CardTitle>
            </CardHeader>
            <CardContent>
              {loading ? (
                <div className="flex items-center justify-center py-12">
                  <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary"></div>
                </div>
              ) : (
                <>
                  <div className="mb-6 flex gap-4 flex-wrap">
                    {ATTENDANCE_STATUS.map(status => (
                      <div key={status.value} className="flex items-center gap-2">
                        <div className={`w-4 h-4 rounded ${status.color}`}></div>
                        <span className="text-sm">{status.label}</span>
                      </div>
                    ))}
                  </div>
                  <div className="grid grid-cols-7 gap-3">
                    {days.map(day => {
                      const dayStatus = attendance[day]?.status || '';
                      return (
                        <div key={day} className="border rounded-lg p-3 space-y-2">
                          <div className="font-semibold text-center text-lg">{day}</div>
                          <Select
                            value={dayStatus}
                            onValueChange={(value) => updateAttendance(day, value)}
                          >
                            <SelectTrigger 
                              className={`h-8 text-xs ${dayStatus ? getStatusColor(dayStatus) + ' text-white' : ''}`}
                              data-testid={`attendance-day-${day}`}
                            >
                              <SelectValue placeholder="-" />
                            </SelectTrigger>
                            <SelectContent>
                              {ATTENDANCE_STATUS.map(status => (
                                <SelectItem key={status.value} value={status.value}>
                                  {status.label}
                                </SelectItem>
                              ))}
                            </SelectContent>
                          </Select>
                        </div>
                      );
                    })}
                  </div>
                </>
              )}
            </CardContent>
          </Card>
        )}

        {!selectedEmployee && projects.length > 0 && (
          <Card>
            <CardContent className="text-center py-12">
              <CalendarIcon size={48} className="mx-auto text-muted-foreground mb-4" />
              <p className="text-muted-foreground">
                Select a project and employee to manage attendance
              </p>
            </CardContent>
          </Card>
        )}
      </div>
    </DashboardLayout>
  );
};

export default Attendance;