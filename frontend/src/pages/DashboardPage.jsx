import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, FileUp } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { resumeApi } from '../api/resumeApi';
import { jobApi } from '../api/jobApi';
import { matchApi } from '../api/matchApi';
import { StatusBadge } from '../components/StatusBadge';

export function DashboardPage() {
  const { user } = useAuth();
  const [resumes, setResumes] = useState([]);
  const [jobs, setJobs] = useState([]);
  const [topMatches, setTopMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function loadDashboard() {
      setLoading(true);
      setError('');
      try {
        const [resumeList, jobList] = await Promise.all([
          resumeApi.list(),
          jobApi.list()
        ]);
        if (!active) return;

        setResumes(resumeList);
        setJobs(jobList);

        if (resumeList.length > 0) {
          const matches = await matchApi.listForResume(resumeList[0].id);
          if (active) {
            setTopMatches(matches.slice(0, 5));
          }
        }
      } catch (err) {
        if (active) {
          setError(err.message || 'Unable to load dashboard summary.');
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadDashboard();
    return () => {
      active = false;
    };
  }, []);

  const analyzedResumes = resumes.filter((r) => r.analysisStatus === 'ANALYZED');
  const latestScore = analyzedResumes[0]?.overallScore ?? null;
  const distinctSkills = new Set(resumes.flatMap((r) => r.skills.map((s) => s.name)));

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <h1>Welcome back, {user?.fullName}</h1>
          <p className="page-subtitle">
            {user?.targetRole
              ? `Target role: ${user.targetRole}`
              : 'Upload a PDF resume to extract skills and generate job recommendations.'}
          </p>
        </div>
        <Link to="/resumes" className="btn btn-primary" style={{ textDecoration: 'none' }}>
          <FileUp size={15} />
          <span>Upload Resume</span>
        </Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-label">Uploaded Resumes</div>
          <div className="stat-value">{loading ? '—' : resumes.length}</div>
          <div className="stat-meta">{analyzedResumes.length} analyzed</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Latest Resume Score</div>
          <div className="stat-value">{loading ? '—' : latestScore !== null ? `${latestScore}/100` : 'N/A'}</div>
          <div className="stat-meta">AI evaluation score</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Identified Skills</div>
          <div className="stat-value">{loading ? '—' : distinctSkills.size}</div>
          <div className="stat-meta">Across your resumes</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Active Jobs</div>
          <div className="stat-value">{loading ? '—' : jobs.length}</div>
          <div className="stat-meta">Available for matching</div>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Recent Resumes</h2>
            <Link to="/resumes" className="btn btn-secondary btn-sm" style={{ textDecoration: 'none' }}>
              View all <ArrowRight size={13} />
            </Link>
          </div>

          {resumes.length === 0 ? (
            <div className="empty-state">
              <strong>No resumes uploaded yet</strong>
              <p>Upload a PDF resume from the Resumes page to run AI analysis.</p>
            </div>
          ) : (
            <div className="table-container">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Title</th>
                    <th>Status</th>
                    <th>Score</th>
                    <th>Skills</th>
                  </tr>
                </thead>
                <tbody>
                  {resumes.slice(0, 5).map((resume) => (
                    <tr key={resume.id}>
                      <td>
                        <Link to={`/resumes/${resume.id}`}>{resume.title}</Link>
                      </td>
                      <td>
                        <StatusBadge status={resume.analysisStatus} />
                      </td>
                      <td>{resume.overallScore !== null ? `${resume.overallScore}%` : '—'}</td>
                      <td>{resume.skillCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Top Job Recommendations</h2>
            <Link to="/recommendations" className="btn btn-secondary btn-sm" style={{ textDecoration: 'none' }}>
              All matches <ArrowRight size={13} />
            </Link>
          </div>

          {topMatches.length === 0 ? (
            <div className="empty-state">
              <strong>No job matches calculated yet</strong>
              <p>Go to Job Matches to run matching for one of your resumes.</p>
            </div>
          ) : (
            <div className="table-container">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Role</th>
                    <th>Company</th>
                    <th>Match</th>
                  </tr>
                </thead>
                <tbody>
                  {topMatches.map((match) => (
                    <tr key={match.id}>
                      <td>
                        <Link to={`/jobs/${match.jobId}`}>{match.jobTitle}</Link>
                      </td>
                      <td>{match.company}</td>
                      <td>
                        <strong>{match.matchPercentage}%</strong>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
