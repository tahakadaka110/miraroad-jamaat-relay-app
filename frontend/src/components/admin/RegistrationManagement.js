import React, { useState, useEffect, useCallback } from 'react';

const RegistrationManagement = ({ apiUrl, getAuthHeaders }) => {
    const [loading, setLoading] = useState(true);
    const [message, setMessage] = useState(null);
    const [requests, setRequests] = useState([]);
    const [filter, setFilter] = useState('pending'); // 'pending', 'approved', 'rejected', 'all'
    const [selectedRequest, setSelectedRequest] = useState(null);
    const [showRejectModal, setShowRejectModal] = useState(false);
    const [rejectionReason, setRejectionReason] = useState('');
    const [actionLoading, setActionLoading] = useState(false);

    const fetchRequests = useCallback(async () => {
        try {
            setLoading(true);
            const statusParam = filter === 'all' ? '' : `?status=${filter}`;
            const res = await fetch(`${apiUrl}/admin/registration/requests${statusParam}`, {
                method: 'GET',
                headers: getAuthHeaders()
            });

            const data = await res.json();

            if (data.success) {
                setRequests(data.requests || []);
            } else {
                setMessage({ type: 'error', text: data.message || 'Failed to fetch requests' });
            }
        } catch (error) {
            console.error('Error fetching registration requests:', error);
            setMessage({ type: 'error', text: 'Failed to fetch registration requests' });
        } finally {
            setLoading(false);
        }
    }, [apiUrl, filter, getAuthHeaders]);

    useEffect(() => {
        fetchRequests();
    }, [fetchRequests]);

    // Auto-dismiss messages
    useEffect(() => {
        if (message) {
            const timer = setTimeout(() => setMessage(null), 5000);
            return () => clearTimeout(timer);
        }
    }, [message]);

    const handleApprove = async (requestId) => {
        if (!window.confirm('Are you sure you want to approve this registration request?')) {
            return;
        }

        setActionLoading(true);
        setMessage(null);

        try {
            const res = await fetch(`${apiUrl}/admin/registration/approve/${requestId}`, {
                method: 'POST',
                headers: getAuthHeaders()
            });

            const data = await res.json();

            if (data.success) {
                setMessage({ type: 'success', text: 'Registration request approved successfully!' });
                fetchRequests(); // Refresh list
            } else {
                setMessage({ type: 'error', text: data.message || 'Failed to approve request' });
            }
        } catch (error) {
            console.error('Error approving request:', error);
            setMessage({ type: 'error', text: 'Failed to approve request' });
        } finally {
            setActionLoading(false);
        }
    };

    const openRejectModal = (request) => {
        setSelectedRequest(request);
        setRejectionReason('');
        setShowRejectModal(true);
    };

    const handleReject = async () => {
        if (!selectedRequest) return;

        setActionLoading(true);
        setMessage(null);

        try {
            const res = await fetch(`${apiUrl}/admin/registration/reject/${selectedRequest.requestId}`, {
                method: 'POST',
                headers: getAuthHeaders(),
                body: JSON.stringify({ rejectionReason })
            });

            const data = await res.json();

            if (data.success) {
                setMessage({ type: 'success', text: 'Registration request rejected' });
                setShowRejectModal(false);
                setSelectedRequest(null);
                setRejectionReason('');
                fetchRequests(); // Refresh list
            } else {
                setMessage({ type: 'error', text: data.message || 'Failed to reject request' });
            }
        } catch (error) {
            console.error('Error rejecting request:', error);
            setMessage({ type: 'error', text: 'Failed to reject request' });
        } finally {
            setActionLoading(false);
        }
    };

    const formatDate = (dateString) => {
        if (!dateString) return 'N/A';
        const date = new Date(dateString);
        return date.toLocaleString('en-IN', {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            hour: '2-digit',
            minute: '2-digit'
        });
    };

    const getStatusBadgeClass = (status) => {
        switch (status) {
            case 'pending':
                return 'status-badge status-pending';
            case 'approved':
                return 'status-badge status-approved';
            case 'rejected':
                return 'status-badge status-rejected';
            default:
                return 'status-badge';
        }
    };

    const pendingCount = requests.filter(r => r.status === 'pending').length;

    return (
        <div className="report-management">
            <h2>Registration Requests</h2>

            {message && (
                <div className={`admin-message ${message.type === 'success' ? 'admin-message-success' : 'admin-message-error'}`}>
                    {message.text}
                </div>
            )}

            {/* Filter Tabs */}
            <div className="registration-filters">
                <button
                    className={`filter-btn ${filter === 'pending' ? 'active' : ''}`}
                    onClick={() => setFilter('pending')}
                >
                    Pending {pendingCount > 0 && <span className="badge">{pendingCount}</span>}
                </button>
                <button
                    className={`filter-btn ${filter === 'approved' ? 'active' : ''}`}
                    onClick={() => setFilter('approved')}
                >
                    Approved
                </button>
                <button
                    className={`filter-btn ${filter === 'rejected' ? 'active' : ''}`}
                    onClick={() => setFilter('rejected')}
                >
                    Rejected
                </button>
                <button
                    className={`filter-btn ${filter === 'all' ? 'active' : ''}`}
                    onClick={() => setFilter('all')}
                >
                    All
                </button>
            </div>

            {loading ? (
                <div className="loading-message">Loading registration requests...</div>
            ) : requests.length === 0 ? (
                <div className="no-requests">
                    <p>No {filter === 'all' ? '' : filter} registration requests found</p>
                </div>
            ) : (
                <div className="requests-grid">
                    {requests.map((request) => (
                        <div key={request.requestId} className="request-card">
                            <div className="request-header">
                                <h3>{request.name}</h3>
                                <span className={getStatusBadgeClass(request.status)}>
                                    {request.status}
                                </span>
                            </div>

                            <div className="request-details">
                                <div className="detail-row">
                                    <span className="detail-label">ITS Number:</span>
                                    <span className="detail-value">{request.itsNumber}</span>
                                </div>
                                <div className="detail-row">
                                    <span className="detail-label">Phone:</span>
                                    <span className="detail-value">{request.phone}</span>
                                </div>
                                <div className="detail-row">
                                    <span className="detail-label">Requested:</span>
                                    <span className="detail-value">{formatDate(request.requestedAt)}</span>
                                </div>
                                {request.reviewedAt && (
                                    <div className="detail-row">
                                        <span className="detail-label">Reviewed:</span>
                                        <span className="detail-value">{formatDate(request.reviewedAt)}</span>
                                    </div>
                                )}
                                {request.reviewedBy && (
                                    <div className="detail-row">
                                        <span className="detail-label">Reviewed By:</span>
                                        <span className="detail-value">{request.reviewedBy}</span>
                                    </div>
                                )}
                            </div>

                            <div className="request-reason">
                                <strong>Reason:</strong>
                                <p>{request.reason}</p>
                            </div>

                            {request.rejectionReason && (
                                <div className="rejection-reason">
                                    <strong>Rejection Reason:</strong>
                                    <p>{request.rejectionReason}</p>
                                </div>
                            )}

                            {request.status === 'pending' && (
                                <div className="request-actions">
                                    <button
                                        className="admin-btn admin-btn-primary"
                                        onClick={() => handleApprove(request.requestId)}
                                        disabled={actionLoading}
                                    >
                                        Approve
                                    </button>
                                    <button
                                        className="admin-btn admin-btn-danger"
                                        onClick={() => openRejectModal(request)}
                                        disabled={actionLoading}
                                    >
                                        Reject
                                    </button>
                                </div>
                            )}
                        </div>
                    ))}
                </div>
            )}

            {/* Reject Modal */}
            {showRejectModal && (
                <div className="modal-overlay" onClick={() => setShowRejectModal(false)}>
                    <div className="modal-content" onClick={(e) => e.stopPropagation()}>
                        <h3>Reject Registration Request</h3>
                        <p>Rejecting request from: <strong>{selectedRequest?.name}</strong></p>

                        <div className="form-group">
                            <label htmlFor="rejectionReason">Rejection Reason (Optional):</label>
                            <textarea
                                id="rejectionReason"
                                value={rejectionReason}
                                onChange={(e) => setRejectionReason(e.target.value)}
                                placeholder="Provide a reason for rejection..."
                                rows="4"
                                className="admin-form-input"
                            />
                        </div>

                        <div className="modal-actions">
                            <button
                                className="admin-btn admin-btn-danger"
                                onClick={handleReject}
                                disabled={actionLoading}
                            >
                                {actionLoading ? 'Rejecting...' : 'Confirm Rejection'}
                            </button>
                            <button
                                className="admin-btn admin-btn-secondary"
                                onClick={() => setShowRejectModal(false)}
                                disabled={actionLoading}
                            >
                                Cancel
                            </button>
                        </div>
                    </div>
                </div>
            )}

            <style jsx>{`
                .registration-filters {
                    display: flex;
                    gap: 0.75rem;
                    margin-bottom: 2rem;
                    flex-wrap: wrap;
                }

                .filter-btn {
                    padding: 0.6rem 1.5rem;
                    font-size: 0.9rem;
                    font-weight: 600;
                    border: 2px solid var(--shadow-primary, rgba(128, 0, 32, 0.2));
                    border-radius: 50px;
                    background: white;
                    color: #666;
                    cursor: pointer;
                    transition: all 0.3s ease;
                    display: inline-flex;
                    align-items: center;
                    gap: 0.5rem;
                }

                .filter-btn:hover {
                    border-color: var(--primary-color, #800020);
                    background: var(--hover-background, rgba(128, 0, 32, 0.05));
                }

                .filter-btn.active {
                    background: linear-gradient(135deg, var(--primary-color, #800020) 0%, var(--primary-color, #800020) 100%);
                    color: white;
                    border-color: var(--primary-color, #800020);
                }

                .filter-btn .badge {
                    background: white;
                    color: var(--primary-color, #800020);
                    padding: 0.2rem 0.5rem;
                    border-radius: 12px;
                    font-size: 0.8rem;
                    font-weight: 700;
                }

                .filter-btn.active .badge {
                    background: rgba(255, 255, 255, 0.9);
                    color: var(--primary-color, #800020);
                }

                .loading-message,
                .no-requests {
                    text-align: center;
                    padding: 3rem;
                    color: #666;
                    font-size: 1rem;
                }

                .requests-grid {
                    display: grid;
                    grid-template-columns: repeat(auto-fill, minmax(350px, 1fr));
                    gap: 1.5rem;
                }

                .request-card {
                    background: rgba(255, 255, 255, 0.95);
                    backdrop-filter: blur(10px);
                    border: 1px solid rgba(2, 57, 96, 0.1);
                    border-radius: 12px;
                    padding: 1.5rem;
                    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
                    transition: all 0.3s ease;
                }

                .request-card:hover {
                    box-shadow: 0 4px 12px var(--shadow-primary, rgba(128, 0, 32, 0.2));
                    transform: translateY(-2px);
                }

                .request-header {
                    display: flex;
                    justify-content: space-between;
                    align-items: flex-start;
                    margin-bottom: 1rem;
                    gap: 1rem;
                }

                .request-header h3 {
                    color: var(--primary-color, #800020);
                    font-size: 1.2rem;
                    font-weight: 600;
                    margin: 0;
                    flex: 1;
                }

                .status-badge {
                    padding: 0.4rem 0.8rem;
                    border-radius: 20px;
                    font-size: 0.75rem;
                    font-weight: 700;
                    text-transform: uppercase;
                    letter-spacing: 0.5px;
                    white-space: nowrap;
                }

                .status-pending {
                    background: linear-gradient(135deg, #fff3cd 0%, #ffeaa7 100%);
                    color: #856404;
                }

                .status-approved {
                    background: linear-gradient(135deg, #d4edda 0%, #c3e6cb 100%);
                    color: #155724;
                }

                .status-rejected {
                    background: linear-gradient(135deg, #f8d7da 0%, #f5c6cb 100%);
                    color: #721c24;
                }

                .request-details {
                    margin-bottom: 1rem;
                }

                .detail-row {
                    display: flex;
                    justify-content: space-between;
                    padding: 0.5rem 0;
                    border-bottom: 1px solid rgba(2, 57, 96, 0.1);
                }

                .detail-label {
                    color: #666;
                    font-weight: 600;
                    font-size: 0.9rem;
                }

                .detail-value {
                    color: #333;
                    font-size: 0.9rem;
                }

                .request-reason,
                .rejection-reason {
                    margin: 1rem 0;
                    padding: 1rem;
                    background: var(--hover-background, rgba(128, 0, 32, 0.05));
                    border-radius: 8px;
                    border-left: 3px solid var(--primary-color, #800020);
                }

                .request-reason strong,
                .rejection-reason strong {
                    color: #666;
                    font-size: 0.9rem;
                    display: block;
                    margin-bottom: 0.5rem;
                }

                .request-reason p,
                .rejection-reason p {
                    color: #333;
                    font-size: 0.9rem;
                    line-height: 1.5;
                    margin: 0;
                }

                .rejection-reason {
                    background: rgba(220, 53, 69, 0.05);
                    border-left-color: #dc3545;
                }

                .request-actions {
                    display: flex;
                    gap: 0.75rem;
                    margin-top: 1rem;
                }

                .request-actions .admin-btn {
                    flex: 1;
                    justify-content: center;
                }

                /* Modal Styles */
                .modal-overlay {
                    position: fixed;
                    top: 0;
                    left: 0;
                    right: 0;
                    bottom: 0;
                    background: rgba(0, 0, 0, 0.5);
                    display: flex;
                    align-items: center;
                    justify-content: center;
                    z-index: 9999;
                    padding: 1rem;
                }

                .modal-content {
                    background: white;
                    border-radius: 12px;
                    padding: 2rem;
                    max-width: 500px;
                    width: 100%;
                    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.2);
                }

                .modal-content h3 {
                    color: var(--primary-color, #800020);
                    font-size: 1.3rem;
                    margin: 0 0 1rem 0;
                }

                .modal-content p {
                    color: #666;
                    margin-bottom: 1.5rem;
                }

                .form-group {
                    margin-bottom: 1.5rem;
                }

                .form-group label {
                    display: block;
                    color: #666;
                    font-weight: 600;
                    margin-bottom: 0.5rem;
                    font-size: 0.9rem;
                }

                .modal-actions {
                    display: flex;
                    gap: 0.75rem;
                }

                .modal-actions .admin-btn {
                    flex: 1;
                    justify-content: center;
                }

                @media (max-width: 768px) {
                    .requests-grid {
                        grid-template-columns: 1fr;
                    }

                    .request-actions {
                        flex-direction: column;
                    }

                    .modal-actions {
                        flex-direction: column;
                    }
                }
            `}</style>
        </div>
    );
};

export default RegistrationManagement;
