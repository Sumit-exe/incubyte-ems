import { Navigate, Route, Routes } from 'react-router'
import { AppLayout } from '@/components/AppLayout'
import { useAuth } from '@/lib/auth'
import { Access } from '@/pages/Access'
import { Dashboard } from '@/pages/Dashboard'
import { EditEmployee, HireEmployee } from '@/pages/EmployeeForm'
import { EmployeePage } from '@/pages/EmployeePage'
import { Employees } from '@/pages/Employees'
import { Insights } from '@/pages/Insights'
import { Landing } from '@/pages/Landing'
import { Login } from '@/pages/Login'
import { Profile } from '@/pages/Profile'
import { Register } from '@/pages/Register'

export function App() {
  const { user } = useAuth()
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route element={<AppLayout />}>
        <Route path="/dashboard" element={<Dashboard />} />
        <Route path="/employees" element={<Employees />} />
        <Route path="/insights/:view?" element={<Insights />} />
        <Route path="/profile" element={<Profile />} />
        <Route path="/employees/new" element={<HireEmployee />} />
        <Route path="/employees/:id" element={<EmployeePage />} />
        <Route path="/employees/:id/edit" element={<EditEmployee />} />
        {user?.role === 'ADMIN' && <Route path="/access" element={<Access />} />}
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
