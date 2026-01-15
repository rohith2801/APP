import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { 
  LayoutDashboard, 
  Users, 
  FolderKanban, 
  UserCheck, 
  Calendar, 
  FileText, 
  LogOut 
} from 'lucide-react';
import { Button } from './ui/button';

export const Sidebar = () => {
  const { user, logout } = useAuth();
  const location = useLocation();

  const isSuperAdmin = user?.role === 'super_admin';

  const menuItems = [
    { icon: LayoutDashboard, label: 'Dashboard', path: '/dashboard', roles: ['super_admin', 'admin'] },
    { icon: Users, label: 'Users', path: '/users', roles: ['super_admin'] },
    { icon: FolderKanban, label: 'Projects', path: '/projects', roles: ['super_admin', 'admin'] },
    { icon: UserCheck, label: 'Employees', path: '/employees', roles: ['super_admin', 'admin'] },
    { icon: Calendar, label: 'Attendance', path: '/attendance', roles: ['super_admin', 'admin'] },
    { icon: FileText, label: 'Reports', path: '/reports', roles: ['super_admin', 'admin'] },
  ];

  const filteredMenuItems = menuItems.filter(item => 
    item.roles.includes(user?.role)
  );

  const isActive = (path) => location.pathname === path;

  return (
    <aside className="w-64 bg-card border-r border-border flex flex-col h-screen sticky top-0">
      <div className="p-6 border-b border-border">
        <h1 className="text-2xl font-bold text-primary">ProAttend</h1>
        <p className="text-sm text-muted-foreground mt-1">
          {isSuperAdmin ? 'Super Admin' : 'Admin Portal'}
        </p>
      </div>

      <nav className="flex-1 p-4 space-y-2">
        {filteredMenuItems.map((item) => {
          const Icon = item.icon;
          return (
            <Link
              key={item.path}
              to={item.path}
              data-testid={`nav-${item.label.toLowerCase().replace(' ', '-')}`}
              className={`flex items-center gap-3 px-4 py-3 rounded-md transition-colors duration-200 ${
                isActive(item.path)
                  ? 'bg-primary text-primary-foreground'
                  : 'text-foreground hover:bg-secondary'
              }`}
            >
              <Icon size={20} />
              <span className="font-medium">{item.label}</span>
            </Link>
          );
        })}
      </nav>

      <div className="p-4 border-t border-border">
        <div className="mb-3 px-4">
          <p className="text-sm font-medium text-foreground">{user?.full_name}</p>
          <p className="text-xs text-muted-foreground">{user?.email}</p>
        </div>
        <Button
          onClick={logout}
          variant="outline"
          className="w-full justify-start gap-3"
          data-testid="logout-button"
        >
          <LogOut size={20} />
          <span>Logout</span>
        </Button>
      </div>
    </aside>
  );
};