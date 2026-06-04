import React from "react";
import { BrowserRouter as Router, Route, Routes, Navigate } from "react-router-dom";
import Login from "./Login";
import Dashboard from "./Dashboard";
import AdminLogin from "./AdminLogin";
import AdminDashboard from "./AdminDashboard";
import UserRegistrationForm from "./components/UserRegistrationForm";

// Simple protected route component for users
const ProtectedRoute = ({ children }) => {
  const isAuthenticated = !!localStorage.getItem("token");
  return isAuthenticated ? children : <Navigate to="/" replace />;
};

// Protected route component for admin users
const AdminProtectedRoute = ({ children }) => {
  const isAdminAuthenticated = !!localStorage.getItem("adminToken");
  return isAdminAuthenticated ? children : <Navigate to="/admin" replace />;
};

function App() {
  const registrationEnabled = process.env.REACT_APP_REGISTRATION_ENABLED === 'true';

  return (
    <Router>
      <Routes>
        {/* User routes */}
        <Route path="/" element={<Login />} />

        {/* Registration route - only available if feature is enabled */}
        {registrationEnabled && (
          <Route path="/register" element={<UserRegistrationForm />} />
        )}

        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <Dashboard />
            </ProtectedRoute>
          }
        />

        {/* Admin routes */}
        <Route path="/admin" element={<AdminLogin />} />
        <Route
          path="/dashboard/admin"
          element={
            <AdminProtectedRoute>
              <AdminDashboard />
            </AdminProtectedRoute>
          }
        />

        {/* Redirect any unmatched route to login */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}

export default App;