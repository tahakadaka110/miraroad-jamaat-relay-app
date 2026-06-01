import React, { useState, useEffect, useMemo } from 'react';

const UserManagement = ({ apiUrl, getAuthHeaders }) => {
  const [users, setUsers] = useState([]);
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [message, setMessage] = useState({ text: '', success: null });
  const [showCreateForm, setShowCreateForm] = useState(false);
  const [showBulkForm, setShowBulkForm] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [allGroups, setAllGroups] = useState([]);
  const [currentPage, setCurrentPage] = useState(1);
  const [usersPerPage] = useState(20);

  const [userForm, setUserForm] = useState({
    itsNumber: '',
    name: '',
    phone: '',
    enable: 'Y',
    groups: []
  });
  const [bulkUserData, setBulkUserData] = useState('');

  // Auto-dismiss success/error messages after 3 seconds
  useEffect(() => {
    if (message.text) {
      const timer = setTimeout(() => {
        setMessage({ text: '', success: null });
      }, 3000);
      return () => clearTimeout(timer);
    }
  }, [message]);

  // Only fetch users when component mounts
  useEffect(() => {
    fetchUsers();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Fetch groups only when create form is shown (lazy loading)
  useEffect(() => {
    if (showCreateForm && allGroups.length === 0) {
      fetchGroups();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [showCreateForm]);

  // Filter users in memory - no API call
  const filteredUsers = useMemo(() => {
    if (!searchQuery.trim()) return users;
    const query = searchQuery.toLowerCase();
    return users.filter(u =>
      u.itsNumber?.toLowerCase().includes(query) ||
      u.name?.toLowerCase().includes(query) ||
      u.phone?.toLowerCase().includes(query)
    );
  }, [users, searchQuery]);

  // Pagination
  const indexOfLastUser = currentPage * usersPerPage;
  const indexOfFirstUser = indexOfLastUser - usersPerPage;
  const currentUsers = filteredUsers.slice(indexOfFirstUser, indexOfLastUser);
  const totalPages = Math.ceil(filteredUsers.length / usersPerPage);

  // Reset to page 1 when search query changes
  useEffect(() => {
    setCurrentPage(1);
  }, [searchQuery]);

  // Fetch groups only when showing edit form
  useEffect(() => {
    if (editingUser && allGroups.length === 0) {
      fetchGroups();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [editingUser]);

  const fetchGroups = async () => {
    try {
      const res = await fetch(`${apiUrl}/admin/groups`, {
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      if (data.success) {
        setAllGroups(data.groups || []);
      }
    } catch (error) {
      console.error('Error fetching groups:', error);
    }
  };

  const fetchUsers = async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await fetch(`${apiUrl}/admin/users`, {
        headers: getAuthHeaders(),
      });

      if (!res.ok) {
        throw new Error(`Server error: ${res.status}`);
      }

      const data = await res.json();
      if (data.success) {
        setUsers(data.users || []);
        setError(null);
      } else {
        setError(data.message || 'Failed to fetch users');
      }
    } catch (error) {
      console.error('Error fetching users:', error);
      setError('Unable to load users. Please check your connection and try again.');
    } finally {
      setLoading(false);
    }
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/users`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify(userForm)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'User created successfully', success: true });
        setShowCreateForm(false);
        setUserForm({ itsNumber: '', name: '', phone: '', enable: 'Y', groups: [] });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to create user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error creating user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleBulkCreate = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/users/bulk-create`, {
        method: 'POST',
        headers: getAuthHeaders(),
        body: JSON.stringify({ bulkUserData })
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'Bulk users created successfully', success: true });
        setShowBulkForm(false);
        setBulkUserData('');
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to create users', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error creating users', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateUser = async (e) => {
    e.preventDefault();
    setLoading(true);
    setMessage({ text: '', success: null });

    try {
      const res = await fetch(`${apiUrl}/admin/users/${editingUser.itsNumber}`, {
        method: 'PUT',
        headers: getAuthHeaders(),
        body: JSON.stringify(userForm)
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'User updated successfully', success: true });
        setEditingUser(null);
        setUserForm({ itsNumber: '', name: '', phone: '', enable: 'Y', groups: [] });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to update user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error updating user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDeleteUser = async (itsNumber) => {
    if (!window.confirm('Delete this user?')) return;

    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/${itsNumber}`, {
        method: 'DELETE',
        headers: getAuthHeaders(),
      });
      const data = await res.json();

      if (data.success) {
        setMessage({ text: 'User deleted successfully', success: true });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to delete user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error deleting user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleEnableAll = async () => {
    if (!window.confirm('Enable all users?')) return;
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/enable-all`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      setMessage({ text: data.success ? 'All users enabled' : 'Failed to enable users', success: data.success });
      if (data.success) fetchUsers();
    } catch (error) {
      setMessage({ text: 'Error enabling users', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDisableAll = async () => {
    if (!window.confirm('Disable all users?')) return;
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/disable-all`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      setMessage({ text: data.success ? 'All users disabled' : 'Failed to disable users', success: data.success });
      if (data.success) fetchUsers();
    } catch (error) {
      setMessage({ text: 'Error disabling users', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleResetUser = async (itsNumber) => {
    if (!window.confirm('Reset this user to inactive status?')) return;
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/${itsNumber}/reset`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      if (data.success) {
        setMessage({ text: 'User reset to inactive', success: true });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to reset user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error resetting user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleEnableUser = async (itsNumber) => {
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/${itsNumber}/enable`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      if (data.success) {
        setMessage({ text: 'User enabled', success: true });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to enable user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error enabling user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleDisableUser = async (itsNumber) => {
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/users/${itsNumber}/disable`, {
        method: 'PUT',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      if (data.success) {
        setMessage({ text: 'User disabled', success: true });
        fetchUsers();
      } else {
        setMessage({ text: data.message || 'Failed to disable user', success: false });
      }
    } catch (error) {
      setMessage({ text: 'Error disabling user', success: false });
    } finally {
      setLoading(false);
    }
  };

  const handleResetAll = async () => {
    if (!window.confirm('Reset all users to inactive status?')) return;
    try {
      setLoading(true);
      const res = await fetch(`${apiUrl}/admin/reset-all-status`, {
        method: 'POST',
        headers: getAuthHeaders(),
      });
      const data = await res.json();
      setMessage({ text: data.success ? 'All users reset to inactive' : 'Failed to reset users', success: data.success });
      if (data.success) fetchUsers();
    } catch (error) {
      setMessage({ text: 'Error resetting users', success: false });
    } finally {
      setLoading(false);
    }
  };

  const startEdit = (user) => {
    setEditingUser(user);
    setUserForm({
      itsNumber: user.itsNumber,
      name: user.name,
      phone: user.phone,
      enable: user.enable,
      groups: user.groups || []
    });
    setShowCreateForm(false);
    setShowBulkForm(false);
  };

  if (loading && users.length === 0) {
    return <div className="admin-loading">Loading users...</div>;
  }

  return (
    <div className="user-management">
      <h2>Manage Mumineen</h2>

      {message.text && (
        <div className={`admin-message ${message.success ? 'admin-message-success' : 'admin-message-error'}`}>
          {message.text}
        </div>
      )}

      {!showCreateForm && !showBulkForm && !editingUser && (
        <>
          {error && !users.length ? (
            <div className="admin-message admin-message-error" style={{ marginTop: '1.5rem' }}>
              <p>{error}</p>
              <button
                className="admin-btn admin-btn-secondary"
                onClick={fetchUsers}
                style={{ marginTop: '1rem' }}
              >
                Retry
              </button>
            </div>
          ) : (
            <>
              <div style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem', flexWrap: 'wrap' }}>
                <button className="bulk-action-btn bulk-action-btn-create" onClick={() => setShowCreateForm(true)}>Create Mumin</button>
                <button className="bulk-action-btn bulk-action-btn-create" onClick={() => setShowBulkForm(true)}>Bulk Create</button>
                <button className="bulk-action-btn bulk-action-btn-enable" onClick={handleEnableAll}>Enable All</button>
                <button className="bulk-action-btn bulk-action-btn-disable" onClick={handleDisableAll}>Disable All</button>
                <button className="bulk-action-btn bulk-action-btn-warning" onClick={handleResetAll}>Reset All</button>
              </div>

              <input
                type="text"
                className="admin-search-input"
                placeholder="Search by ITS Number, Name, or Phone..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />

              <div style={{ overflowX: 'auto', marginTop: '1rem' }}>
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>ITS Number</th>
                      <th>Name</th>
                      <th>Phone</th>
                      <th>Status</th>
                      <th>Active</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {currentUsers.length === 0 ? (
                      <tr>
                        <td colSpan="6" style={{ textAlign: 'center', padding: '2rem', color: '#8b6f47' }}>
                          {searchQuery ? 'No users match your search' : 'No users found'}
                        </td>
                      </tr>
                    ) : (
                      currentUsers.map((user) => (
                        <tr key={user.itsNumber}>
                          <td><span style={{ fontWeight: 600, color: '#8b6f47' }}>{user.itsNumber}</span></td>
                          <td>{user.name}</td>
                          <td>{user.phone}</td>
                          <td>
                            <span className={`status-badge ${user.enable === 'Y' ? 'status-badge-active' : 'status-badge-inactive'}`}>
                              {user.enable === 'Y' ? 'Enabled' : 'Disabled'}
                            </span>
                          </td>
                          <td>
                            <span className={`status-badge ${user.active === 'Y' ? 'status-badge-success' : 'status-badge-inactive'}`}>
                              {user.active === 'Y' ? 'Active' : 'Inactive'}
                            </span>
                          </td>
                          <td>
                            <div className="table-actions-cell">
                              <button
                                className="table-action-btn table-action-btn-warning"
                                onClick={() => handleResetUser(user.itsNumber)}
                                title="Reset to Inactive"
                              >
                                Reset
                              </button>
                              {user.enable === 'Y' ? (
                                <button
                                  className="table-action-btn table-action-btn-disable"
                                  onClick={() => handleDisableUser(user.itsNumber)}
                                  title="Disable User"
                                >
                                  Disable
                                </button>
                              ) : (
                                <button
                                  className="table-action-btn table-action-btn-enable"
                                  onClick={() => handleEnableUser(user.itsNumber)}
                                  title="Enable User"
                                >
                                  Enable
                                </button>
                              )}
                              <button
                                className="table-action-btn table-action-btn-primary"
                                onClick={() => startEdit(user)}
                                title="Edit User"
                              >
                                Edit
                              </button>
                              <button
                                className="table-action-btn table-action-btn-danger"
                                onClick={() => handleDeleteUser(user.itsNumber)}
                                title="Delete User"
                              >
                                Delete
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>

              {totalPages > 1 && (
                <div className="pagination-container">
                  <div className="pagination-info">
                    Showing {indexOfFirstUser + 1} to {Math.min(indexOfLastUser, filteredUsers.length)} of {filteredUsers.length} users
                  </div>
                  <div className="pagination-controls">
                    <button
                      className="pagination-btn"
                      onClick={() => setCurrentPage(prev => Math.max(prev - 1, 1))}
                      disabled={currentPage === 1}
                    >
                      Previous
                    </button>
                    <div className="pagination-page-numbers">
                      {[...Array(totalPages)].map((_, index) => {
                        const page = index + 1;
                        if (
                          page === 1 ||
                          page === totalPages ||
                          (page >= currentPage - 1 && page <= currentPage + 1)
                        ) {
                          return (
                            <button
                              key={page}
                              className={`pagination-page-btn ${currentPage === page ? 'active' : ''}`}
                              onClick={() => setCurrentPage(page)}
                            >
                              {page}
                            </button>
                          );
                        } else if (page === currentPage - 2 || page === currentPage + 2) {
                          return <span key={page} className="pagination-ellipsis">...</span>;
                        }
                        return null;
                      })}
                    </div>
                    <button
                      className="pagination-btn"
                      onClick={() => setCurrentPage(prev => Math.min(prev + 1, totalPages))}
                      disabled={currentPage === totalPages}
                    >
                      Next
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </>
      )}

      {showCreateForm && (
        <form onSubmit={handleCreateUser} className="admin-form">
          <h3>Create Mumin</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">ITS Number *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="ITS Number"
              value={userForm.itsNumber}
              onChange={(e) => setUserForm({ ...userForm, itsNumber: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Name *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Name"
              value={userForm.name}
              onChange={(e) => setUserForm({ ...userForm, name: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Phone *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Phone"
              value={userForm.phone}
              onChange={(e) => setUserForm({ ...userForm, phone: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Status</label>
            <select
              className="admin-form-input"
              value={userForm.enable}
              onChange={(e) => setUserForm({ ...userForm, enable: e.target.value })}
            >
              <option value="Y">Enabled</option>
              <option value="N">Disabled</option>
            </select>
          </div>
          {allGroups && allGroups.length > 0 && (
            <div className="admin-form-group">
              <label className="admin-form-label">Groups</label>
              <div className="group-checkbox-container">
                {allGroups.map(group => (
                  <label key={group.groupId} className="admin-form-checkbox">
                    <input
                      type="checkbox"
                      checked={userForm.groups.includes(group.groupId)}
                      onChange={(e) => {
                        if (e.target.checked) {
                          setUserForm({
                            ...userForm,
                            groups: [...userForm.groups, group.groupId]
                          });
                        } else {
                          setUserForm({
                            ...userForm,
                            groups: userForm.groups.filter(id => id !== group.groupId)
                          });
                        }
                      }}
                    />
                    <span>{group.name}</span>
                  </label>
                ))}
              </div>
            </div>
          )}
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>Create</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => setShowCreateForm(false)}>Cancel</button>
          </div>
        </form>
      )}

      {showBulkForm && (
        <form onSubmit={handleBulkCreate} className="admin-form">
          <h3>Bulk Create Mumineen</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">User Data</label>
            <textarea
              className="admin-form-input"
              placeholder="Format: ITS Number, Name, Phone Number, Groups (semicolon-separated)&#10;Example:&#10;12345678, John Doe, 9876543210, groupId1;groupId2"
              value={bulkUserData}
              onChange={(e) => setBulkUserData(e.target.value)}
              rows={10}
              required
              style={{ fontFamily: 'monospace', fontSize: '0.9rem' }}
            />
          </div>
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>Create Mumineen</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => setShowBulkForm(false)}>Cancel</button>
          </div>
        </form>
      )}

      {editingUser && (
        <form onSubmit={handleUpdateUser} className="admin-form">
          <h3>Edit Mumin</h3>
          <div className="admin-form-group">
            <label className="admin-form-label">ITS Number</label>
            <input type="text" className="admin-form-input" value={userForm.itsNumber} disabled />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Name *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Name"
              value={userForm.name}
              onChange={(e) => setUserForm({ ...userForm, name: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Phone *</label>
            <input
              type="text"
              className="admin-form-input"
              placeholder="Phone"
              value={userForm.phone}
              onChange={(e) => setUserForm({ ...userForm, phone: e.target.value })}
              required
            />
          </div>
          <div className="admin-form-group">
            <label className="admin-form-label">Status</label>
            <select
              className="admin-form-input"
              value={userForm.enable}
              onChange={(e) => setUserForm({ ...userForm, enable: e.target.value })}
            >
              <option value="Y">Enabled</option>
              <option value="N">Disabled</option>
            </select>
          </div>
          {allGroups && allGroups.length > 0 && (
            <div className="admin-form-group">
              <label className="admin-form-label">Groups</label>
              <div className="group-checkbox-container">
                {allGroups.map(group => (
                  <label key={group.groupId} className="admin-form-checkbox">
                    <input
                      type="checkbox"
                      checked={userForm.groups.includes(group.groupId)}
                      onChange={(e) => {
                        if (e.target.checked) {
                          setUserForm({
                            ...userForm,
                            groups: [...userForm.groups, group.groupId]
                          });
                        } else {
                          setUserForm({
                            ...userForm,
                            groups: userForm.groups.filter(id => id !== group.groupId)
                          });
                        }
                      }}
                    />
                    <span>{group.name}</span>
                  </label>
                ))}
              </div>
            </div>
          )}
          <div className="admin-btn-group">
            <button type="submit" className="admin-btn admin-btn-primary" disabled={loading}>Update</button>
            <button type="button" className="admin-btn admin-btn-secondary" onClick={() => setEditingUser(null)}>Cancel</button>
          </div>
        </form>
      )}
    </div>
  );
};

export default UserManagement;
