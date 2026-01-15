import React, { useState, useEffect } from 'react';
import { DashboardLayout } from '../components/DashboardLayout';
import { useAuth } from '../contexts/AuthContext';
import { createApiClient, downloadFile } from '../utils/api';
import { Button } from '../components/ui/button';
import { Label } from '../components/ui/label';
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/card';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../components/ui/select';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '../components/ui/table';
import { FileDown, FileText, FileSpreadsheet } from 'lucide-react';
import { toast } from 'sonner';

const MONTHS = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December'
];

const Reports = () => {
  const { token } = useAuth();
  const [projects, setProjects] = useState([]);
  const [selectedProject, setSelectedProject] = useState('');
  const [selectedMonth, setSelectedMonth] = useState(new Date().getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState(new Date().getFullYear());
  const [reportData, setReportData] = useState([]);
  const [loading, setLoading] = useState(false);
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    fetchProjects();
  }, []);

  useEffect(() => {
    if (selectedProject) {
      fetchReportData();
    }
  }, [selectedProject, selectedMonth, selectedYear]);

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

  const fetchReportData = async () => {
    setLoading(true);
    try {
      const api = createApiClient(token);
      const [attendanceRes, employeesRes] = await Promise.all([
        api.get('/attendance', {
          params: {
            project_id: selectedProject,
            month: selectedMonth,
            year: selectedYear
          }
        }),
        api.get('/employees', {
          params: { project_id: selectedProject }
        })
      ]);

      const employeeMap = {};
      employeesRes.data.forEach(emp => {
        employeeMap[emp.id] = emp;
      });

      const reportItems = attendanceRes.data.map(att => {
        const employee = employeeMap[att.employee_id] || {};
        const statusCount = { present: 0, absent: 0, leave: 0, holiday: 0 };
        
        Object.values(att.records || {}).forEach(record => {
          const status = record.status;
          if (statusCount.hasOwnProperty(status)) {
            statusCount[status]++;
          }
        });

        return {
          employeeId: att.employee_id,
          employeeName: employee.name || 'N/A',
          department: employee.department || '-',
          position: employee.position || '-',
          present: statusCount.present,
          absent: statusCount.absent,
          leave: statusCount.leave,
          holiday: statusCount.holiday,
          total: Object.values(att.records || {}).length
        };
      });

      setReportData(reportItems);
    } catch (error) {
      toast.error('Failed to fetch report data');
    } finally {
      setLoading(false);
    }
  };

  const handleExport = async (format) => {
    setExporting(true);
    try {
      const api = createApiClient(token);
      const response = await api.get('/reports/export', {
        params: {
          format,
          project_id: selectedProject,
          month: selectedMonth,
          year: selectedYear
        },
        responseType: 'blob'
      });

      const filename = format === 'pdf' 
        ? `attendance_report_${selectedMonth}_${selectedYear}.pdf`
        : `attendance_report_${selectedMonth}_${selectedYear}.xlsx`;
      
      downloadFile(response.data, filename);
      toast.success(`Report exported as ${format.toUpperCase()}`);
    } catch (error) {
      toast.error('Failed to export report');
    } finally {
      setExporting(false);
    }
  };

  const selectedProjectName = projects.find(p => p.id === selectedProject)?.name || '';

  return (
    <DashboardLayout>
      <div className="space-y-6" data-testid="reports-page">
        <div>
          <h1 className="text-4xl font-bold text-foreground">Reports</h1>
          <p className="text-muted-foreground mt-2">Generate and export attendance reports</p>
        </div>

        <Card>
          <CardHeader>
            <CardTitle>Report Filters</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <div className="space-y-2">
                <Label>Project</Label>
                <Select value={selectedProject} onValueChange={setSelectedProject}>
                  <SelectTrigger data-testid="report-project-select">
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
                <Label>Month</Label>
                <Select value={selectedMonth.toString()} onValueChange={(v) => setSelectedMonth(parseInt(v))}>
                  <SelectTrigger data-testid="report-month-select">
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
                  <SelectTrigger data-testid="report-year-select">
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

        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <CardTitle>
              {selectedProjectName} - {MONTHS[selectedMonth - 1]} {selectedYear}
            </CardTitle>
            <div className="flex gap-2">
              <Button
                onClick={() => handleExport('pdf')}
                disabled={exporting || reportData.length === 0}
                variant="outline"
                data-testid="export-pdf-button"
              >
                <FileText size={18} className="mr-2" />
                Export PDF
              </Button>
              <Button
                onClick={() => handleExport('excel')}
                disabled={exporting || reportData.length === 0}
                variant="outline"
                data-testid="export-excel-button"
              >
                <FileSpreadsheet size={18} className="mr-2" />
                Export Excel
              </Button>
            </div>
          </CardHeader>
          <CardContent>
            {loading ? (
              <div className="flex items-center justify-center py-12">
                <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary"></div>
              </div>
            ) : (
              <Table>
                <TableHeader>
                  <TableRow>
                    <TableHead>Employee</TableHead>
                    <TableHead>Department</TableHead>
                    <TableHead>Position</TableHead>
                    <TableHead className="text-center">Present</TableHead>
                    <TableHead className="text-center">Absent</TableHead>
                    <TableHead className="text-center">Leave</TableHead>
                    <TableHead className="text-center">Holiday</TableHead>
                    <TableHead className="text-center">Total Days</TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>
                  {reportData.map((row, index) => (
                    <TableRow key={row.employeeId || index}>
                      <TableCell className="font-medium">{row.employeeName}</TableCell>
                      <TableCell>{row.department}</TableCell>
                      <TableCell>{row.position}</TableCell>
                      <TableCell className="text-center">{row.present}</TableCell>
                      <TableCell className="text-center">{row.absent}</TableCell>
                      <TableCell className="text-center">{row.leave}</TableCell>
                      <TableCell className="text-center">{row.holiday}</TableCell>
                      <TableCell className="text-center font-semibold">{row.total}</TableCell>
                    </TableRow>
                  ))}
                  {reportData.length === 0 && (
                    <TableRow>
                      <TableCell colSpan={8} className="text-center text-muted-foreground py-12">
                        No attendance data found for the selected filters.
                      </TableCell>
                    </TableRow>
                  )}
                </TableBody>
              </Table>
            )}
          </CardContent>
        </Card>
      </div>
    </DashboardLayout>
  );
};

export default Reports;