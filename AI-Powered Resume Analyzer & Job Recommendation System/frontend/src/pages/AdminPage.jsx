import { useEffect, useState } from 'react';
import { Edit2, Plus, Trash2, X } from 'lucide-react';
import { adminApi } from '../api/adminApi';
import { jobApi } from '../api/jobApi';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

const EMPTY_JOB_FORM = {
  title: '',
  company: '',
  location: '',
  employmentType: 'FULL_TIME',
  experienceLevel: 'MID',
  minYearsExperience: 2,
  salaryRange: '',
  description: '',
  requiredSkillsText: '',
  active: true
};

export function AdminPage() {
  const { user: currentAdmin } = useAuth();
  const [overview, setOverview] = useState(null);
  const [activeTab, setActiveTab] = useState('jobs');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editingJobId, setEditingJobId] = useState(null);
  const [jobForm, setJobForm] = useState(EMPTY_JOB_FORM);
  const [savingJob, setSavingJob] = useState(false);

  const loadOverview = async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminApi.getOverview();
      setOverview(data);
    } catch (err) {
      setError(err.message || 'Unable to load admin dashboard.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOverview();
  }, []);

  const openCreateModal = () => {
    setEditingJobId(null);
    setJobForm(EMPTY_JOB_FORM);
    setModalOpen(true);
  };

  const openEditModal = (job) => {
    setEditingJobId(job.id);
    setJobForm({
      title: job.title,
      company: job.company,
      location: job.location,
      employmentType: job.employmentType,
      experienceLevel: job.experienceLevel,
      minYearsExperience: job.minYearsExperience,
      salaryRange: job.salaryRange || '',
      description: job.description,
      requiredSkillsText: job.requiredSkills.map((s) => s.name).join(', '),
      active: job.active
    });
    setModalOpen(true);
  };

  const handleSaveJob = async (e) => {
    e.preventDefault();
    setError('');
    setStatusMessage('');

    const skills = jobForm.requiredSkillsText
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    if (skills.length === 0) {
      setError('Please enter at least one comma-separated required skill.');
      return;
    }

    const payload = {
      title: jobForm.title.trim(),
      company: jobForm.company.trim(),
      location: jobForm.location.trim(),
      employmentType: jobForm.employmentType,
      experienceLevel: jobForm.experienceLevel,
      minYearsExperience: Number(jobForm.minYearsExperience) || 0,
      salaryRange: jobForm.salaryRange.trim() || null,
      description: jobForm.description.trim(),
      active: jobForm.active,
      requiredSkills: skills
    };

    setSavingJob(true);
    try {
      if (editingJobId) {
        await jobApi.update(editingJobId, payload);
        setStatusMessage('Job listing updated.');
      } else {
        await jobApi.create(payload);
        setStatusMessage('New job listing created.');
      }
      setModalOpen(false);
      await loadOverview();
    } catch (err) {
      setError(err.message || 'Failed to save job listing.');
    } finally {
      setSavingJob(false);
    }
  };

  const handleToggleJobStatus = async (job) => {
    setError('');
    setStatusMessage('');
    try {
      await jobApi.setStatus(job.id, !job.active);
      setStatusMessage(`Job "${job.title}" marked ${!job.active ? 'active' : 'inactive'}.`);
      await loadOverview();
    } catch (err) {
      setError(err.message || 'Failed to update job status.');
    }
  };

  const handleDeleteJob = async (job) => {
    if (!window.confirm(`Delete job "${job.title}"? This also removes its match scores.`)) {
      return;
    }
    setError('');
    setStatusMessage('');
    try {
      await jobApi.remove(job.id);
      setStatusMessage('Job listing deleted.');
      await loadOverview();
    } catch (err) {
      setError(err.message || 'Failed to delete job.');
    }
  };

  const handleUpdateUser = async (targetUser, role, active) => {
    setError('');
    setStatusMessage('');
    try {
      await adminApi.updateUser(targetUser.id, { role, active });
      setStatusMessage(`Updated account settings for ${targetUser.email}.`);
      await loadOverview();
    } catch (err) {
      setError(err.message || 'Failed to update user.');
    }
  };

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Admin Dashboard</h1>
          <p className="page-subtitle">Manage job postings, monitor platform usage, and administer user roles.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreateModal}>
          <Plus size={15} />
          <span>New Job Posting</span>
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {statusMessage && <div className="alert alert-success">{statusMessage}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-label">Total Users</div>
          <div className="stat-value">{loading ? '—' : overview?.totalUsers ?? 0}</div>
          <div className="stat-meta">{overview?.activeUsers ?? 0} active accounts</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Total Resumes</div>
          <div className="stat-value">{loading ? '—' : overview?.totalResumes ?? 0}</div>
          <div className="stat-meta">{overview?.analyzedResumes ?? 0} analyzed</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Job Postings</div>
          <div className="stat-value">{loading ? '—' : overview?.totalJobs ?? 0}</div>
          <div className="stat-meta">{overview?.activeJobs ?? 0} active</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Tracked Skills</div>
          <div className="stat-value">{loading ? '—' : overview?.totalSkills ?? 0}</div>
          <div className="stat-meta">Normalized catalog</div>
        </div>
      </div>

      <div className="card">
        <div className="tabs">
          <button
            type="button"
            className={`tab-btn ${activeTab === 'jobs' ? 'active' : ''}`}
            onClick={() => setActiveTab('jobs')}
          >
            Job Postings ({overview?.jobs?.length ?? 0})
          </button>
          <button
            type="button"
            className={`tab-btn ${activeTab === 'users' ? 'active' : ''}`}
            onClick={() => setActiveTab('users')}
          >
            Registered Users ({overview?.users?.length ?? 0})
          </button>
        </div>

        {loading ? (
          <div className="empty-state">Loading administration data...</div>
        ) : activeTab === 'jobs' ? (
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Company</th>
                  <th>Level</th>
                  <th>Status</th>
                  <th>Required Skills</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {overview?.jobs?.map((job) => (
                  <tr key={job.id}>
                    <td>
                      <strong>{job.title}</strong>
                      <div className="form-hint">{job.location}</div>
                    </td>
                    <td>{job.company}</td>
                    <td>{job.experienceLevel}</td>
                    <td>
                      <StatusBadge status={job.active ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                    <td>
                      <div className="tag-list">
                        {job.requiredSkills.map((s) => (
                          <span key={s.id} className="badge badge-blue">{s.name}</span>
                        ))}
                      </div>
                    </td>
                    <td>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEditModal(job)}
                        >
                          <Edit2 size={13} />
                          <span>Edit</span>
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => handleToggleJobStatus(job)}
                        >
                          {job.active ? 'Deactivate' : 'Activate'}
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDeleteJob(job)}
                          title="Delete job"
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Target Role</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {overview?.users?.map((u) => {
                  const isSelf = currentAdmin?.id === u.id;
                  return (
                    <tr key={u.id}>
                      <td>{u.fullName}</td>
                      <td>{u.email}</td>
                      <td>
                        <span className="badge badge-blue">{u.role}</span>
                      </td>
                      <td>
                        <StatusBadge status={u.active ? 'ACTIVE' : 'INACTIVE'} />
                      </td>
                      <td>{u.targetRole || '—'}</td>
                      <td>
                        {isSelf ? (
                          <span className="form-hint">Current session</span>
                        ) : (
                          <div style={{ display: 'flex', gap: 6 }}>
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() =>
                                handleUpdateUser(u, u.role === 'ADMIN' ? 'USER' : 'ADMIN', u.active)
                              }
                            >
                              {u.role === 'ADMIN' ? 'Set USER' : 'Make ADMIN'}
                            </button>
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => handleUpdateUser(u, u.role, !u.active)}
                            >
                              {u.active ? 'Deactivate' : 'Activate'}
                            </button>
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <div className="modal-overlay" role="dialog" aria-modal="true">
          <div className="modal-card">
            <div className="card-header">
              <h2 className="card-title">{editingJobId ? 'Edit Job Posting' : 'Create Job Posting'}</h2>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setModalOpen(false)}
                aria-label="Close modal"
              >
                <X size={14} />
              </button>
            </div>

            <form onSubmit={handleSaveJob}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Job title</label>
                  <input
                    type="text"
                    className="form-input"
                    value={jobForm.title}
                    onChange={(e) => setJobForm((f) => ({ ...f, title: e.target.value }))}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Company</label>
                  <input
                    type="text"
                    className="form-input"
                    value={jobForm.company}
                    onChange={(e) => setJobForm((f) => ({ ...f, company: e.target.value }))}
                    required
                  />
                </div>
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Location</label>
                  <input
                    type="text"
                    className="form-input"
                    value={jobForm.location}
                    onChange={(e) => setJobForm((f) => ({ ...f, location: e.target.value }))}
                    required
                  />
                </div>
                <div className="form-group">
                  <label className="form-label">Salary range</label>
                  <input
                    type="text"
                    className="form-input"
                    value={jobForm.salaryRange}
                    onChange={(e) => setJobForm((f) => ({ ...f, salaryRange: e.target.value }))}
                    placeholder="e.g. 15 - 22 LPA"
                  />
                </div>
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Employment type</label>
                  <select
                    className="form-select"
                    value={jobForm.employmentType}
                    onChange={(e) => setJobForm((f) => ({ ...f, employmentType: e.target.value }))}
                  >
                    <option value="FULL_TIME">Full Time</option>
                    <option value="PART_TIME">Part Time</option>
                    <option value="CONTRACT">Contract</option>
                    <option value="INTERNSHIP">Internship</option>
                    <option value="REMOTE">Remote</option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Experience level</label>
                  <select
                    className="form-select"
                    value={jobForm.experienceLevel}
                    onChange={(e) => setJobForm((f) => ({ ...f, experienceLevel: e.target.value }))}
                  >
                    <option value="ENTRY">Entry</option>
                    <option value="JUNIOR">Junior</option>
                    <option value="MID">Mid</option>
                    <option value="SENIOR">Senior</option>
                    <option value="LEAD">Lead</option>
                  </select>
                </div>
              </div>

              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Minimum years experience</label>
                  <input
                    type="number"
                    min={0}
                    max={40}
                    className="form-input"
                    value={jobForm.minYearsExperience}
                    onChange={(e) => setJobForm((f) => ({ ...f, minYearsExperience: e.target.value }))}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Required skills (comma-separated)</label>
                  <input
                    type="text"
                    className="form-input"
                    value={jobForm.requiredSkillsText}
                    onChange={(e) => setJobForm((f) => ({ ...f, requiredSkillsText: e.target.value }))}
                    placeholder="Java, Spring Boot, MySQL, React"
                    required
                  />
                </div>
              </div>

              <div className="form-group">
                <label className="form-label">Job description (min 20 characters)</label>
                <textarea
                  rows={4}
                  className="form-textarea"
                  value={jobForm.description}
                  onChange={(e) => setJobForm((f) => ({ ...f, description: e.target.value }))}
                  minLength={20}
                  required
                />
              </div>

              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 8, marginBottom: 16, fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={jobForm.active}
                  onChange={(e) => setJobForm((f) => ({ ...f, active: e.target.checked }))}
                />
                Job is active and visible for candidate matching
              </label>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8 }}>
                <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={savingJob}>
                  {savingJob ? 'Saving...' : editingJobId ? 'Save Changes' : 'Create Job'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
