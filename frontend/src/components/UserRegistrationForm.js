import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import './UserRegistrationForm.css';

const UserRegistrationForm = () => {
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState(null);
    const navigate = useNavigate();

    const [formData, setFormData] = useState({
        itsNumber: '',
        name: '',
        phone: '',
        reason: ''
    });

    const apiUrl = process.env.REACT_APP_API_BASE_URL;

    const handleChange = (e) => {
        setFormData({
            ...formData,
            [e.target.name]: e.target.value
        });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        setMessage(null);

        try {
            const res = await fetch(`${apiUrl}/registration/submit`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(formData)
            });

            const data = await res.json();

            if (data.success) {
                setMessage({ type: 'success', text: data.message });
                setFormData({ itsNumber: '', name: '', phone: '', reason: '' });

                // Redirect to login after 3 seconds
                setTimeout(() => {
                    navigate('/');
                }, 3000);
            } else {
                setMessage({ type: 'error', text: data.message });
            }
        } catch (error) {
            console.error('Error submitting registration:', error);
            setMessage({ type: 'error', text: 'Network error. Please check your connection and try again.' });
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="registration-container">
            <div className="registration-card">
                <h1>Request Portal Access</h1>
                <p className="registration-subtitle">Fill in the form below to request access to the Jamaat Relay Portal</p>

                {message && (
                    <div className={`message ${message.type === 'success' ? 'success' : 'error'}`}>
                        {message.text}
                    </div>
                )}

                <form onSubmit={handleSubmit} className="registration-form">
                    <div className="form-group">
                        <label htmlFor="itsNumber">ITS Number *</label>
                        <input
                            type="text"
                            id="itsNumber"
                            name="itsNumber"
                            value={formData.itsNumber}
                            onChange={handleChange}
                            required
                            placeholder="Enter your ITS number"
                            disabled={loading}
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="name">Full Name *</label>
                        <input
                            type="text"
                            id="name"
                            name="name"
                            value={formData.name}
                            onChange={handleChange}
                            required
                            placeholder="Enter your full name"
                            disabled={loading}
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="phone">Phone Number *</label>
                        <input
                            type="tel"
                            id="phone"
                            name="phone"
                            value={formData.phone}
                            onChange={handleChange}
                            required
                            placeholder="Enter your phone number"
                            disabled={loading}
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="reason">Reason for Access *</label>
                        <textarea
                            id="reason"
                            name="reason"
                            value={formData.reason}
                            onChange={handleChange}
                            required
                            placeholder="Please explain why you need access"
                            rows="4"
                            disabled={loading}
                        />
                        <small>Your request will be reviewed by an administrator</small>
                    </div>

                    <button type="submit" className="btn-primary" disabled={loading}>
                        {loading ? 'Submitting...' : 'Submit Request'}
                    </button>

                    <button
                        type="button"
                        onClick={() => navigate('/')}
                        className="btn-secondary"
                        disabled={loading}
                    >
                        Back to Login
                    </button>
                </form>
            </div>
        </div>
    );
};

export default UserRegistrationForm;
