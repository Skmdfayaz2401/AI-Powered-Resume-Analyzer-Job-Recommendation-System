import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search } from 'lucide-react';
import { jobApi } from '../api/jobApi';

const EXPERIENCE_LEVELS = ['', 'ENTRY', 'JUNIOR', 'MID', 'SENIOR', 'LEAD'];
const EMPLOYMENT_TYPES = ['', 'FULL_TIME', 'PART_TIME', 'CONTRACT', 'INTERNSHIP', 'REMOTE'];

export function JobsPage() {
  const [jobs, setJobs] = useState([]);
  const [keyword, setKeyword] = useState('');
  const [experienceLevel, setExperienceLevel] = useState('');
  const [employmentType, setEmploymentType] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchJobs = async (filters = {}) => {
    setLoading(true);
    setError('');
    try {
      const list = await jobApi.list(filters);
      setJobs(list);
    } catch (err) {
      setError(err.message || 'Unable to load job listings.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchJobs();
  }, []);

  const handleFilter = (e) => {
    e.preventDefault();
    fetchJobs({ keyword, experienceLevel, employmentType });
  };

  const handleReset = () => {
    setKeyword('');
    setExperienceLevel('');
    setEmploymentType('');
    fetchJobs({});
  };

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Job Listings</h1>
          <p className="page-subtitle">Browse active roles and evaluate how your uploaded resumes match required skills.</p>
        </div>
      </div>

      <form className="card" onSubmit={handleFilter}>
        <div className="toolbar" style={{ marginBottom: 0 }}>
          <input
            type="text"
            className="form-input"
            style={{ flex: '2 1 220px' }}
            placeholder="Search by title, company, or location..."
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
          <select
            className="form-select"
            style={{ flex: '1 1 150px' }}
            value={experienceLevel}
            onChange={(e) => setExperienceLevel(e.target.value)}
            aria-label="Filter by experience level"
          >
            <option value="">All experience levels</option>
            {EXPERIENCE_LEVELS.filter(Boolean).map((lvl) => (
              <option key={lvl} value={lvl}>{lvl}</option>
            ))}
          </select>
          <select
            className="form-select"
            style={{ flex: '1 1 150px' }}
            value={employmentType}
            onChange={(e) => setEmploymentType(e.target.value)}
            aria-label="Filter by employment type"
          >
            <option value="">All employment types</option>
            {EMPLOYMENT_TYPES.filter(Boolean).map((type) => (
              <option key={type} value={type}>{type.replace(/_/g, ' ')}</option>
            ))}
          </select>
          <button type="submit" className="btn btn-primary">
            <Search size={14} />
            <span>Filter</span>
          </button>
          <button type="button" className="btn btn-secondary" onClick={handleReset}>
            Reset
          </button>
        </div>
      </form>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        {loading ? (
          <div className="empty-state">Loading job listings...</div>
        ) : jobs.length === 0 ? (
          <div className="empty-state">
            <strong>No matching jobs found</strong>
            <p>Try adjusting your search keywords or filters.</p>
          </div>
        ) : (
          <div className="table-container">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Job Title</th>
                  <th>Company</th>
                  <th>Location</th>
                  <th>Level</th>
                  <th>Type</th>
                  <th>Required Skills</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {jobs.map((job) => (
                  <tr key={job.id}>
                    <td>
                      <Link to={`/jobs/${job.id}`} style={{ fontWeight: 600 }}>
                        {job.title}
                      </Link>
                      {job.salaryRange && <div className="form-hint">{job.salaryRange}</div>}
                    </td>
                    <td>{job.company}</td>
                    <td>{job.location}</td>
                    <td>
                      <span className="badge badge-neutral">{job.experienceLevel}</span>
                    </td>
                    <td>{job.employmentType.replace(/_/g, ' ')}</td>
                    <td>
                      <div className="tag-list">
                        {job.requiredSkills.slice(0, 4).map((skill) => (
                          <span key={skill.id} className="badge badge-blue">
                            {skill.name}
                          </span>
                        ))}
                        {job.requiredSkills.length > 4 && (
                          <span className="form-hint">+{job.requiredSkills.length - 4} more</span>
                        )}
                      </div>
                    </td>
                    <td>
                      <Link
                        to={`/jobs/${job.id}`}
                        className="btn btn-secondary btn-sm"
                        style={{ textDecoration: 'none' }}
                      >
                        Details
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
