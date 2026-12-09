import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Target } from 'lucide-react';
import { jobApi } from '../api/jobApi';
import { resumeApi } from '../api/resumeApi';
import { matchApi } from '../api/matchApi';

export function JobDetailPage() {
  const { id } = useParams();

  const [job, setJob] = useState(null);
  const [resumes, setResumes] = useState([]);
  const [selectedResumeId, setSelectedResumeId] = useState('');
  const [matchResult, setMatchResult] = useState(null);

  const [loading, setLoading] = useState(true);
  const [matching, setMatching] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;

    async function load() {
      setLoading(true);
      setError('');
      try {
        const [jobData, resumeList] = await Promise.all([
          jobApi.getById(id),
          resumeApi.list()
        ]);
        if (!active) return;
        setJob(jobData);
        setResumes(resumeList);
        if (resumeList.length > 0) {
          setSelectedResumeId(String(resumeList[0].id));
        }
      } catch (err) {
        if (active) setError(err.message || 'Failed to load job details.');
      } finally {
        if (active) setLoading(false);
      }
    }

    load();
    return () => {
      active = false;
    };
  }, [id]);

  const handleCheckMatch = async () => {
    if (!selectedResumeId) return;
    setError('');
    setMatching(true);
    try {
      const result = await matchApi.matchSingleJob(selectedResumeId, id);
      setMatchResult(result);
    } catch (err) {
      setError(err.message || 'Unable to compute match for this job.');
    } finally {
      setMatching(false);
    }
  };

  if (loading) {
    return <div className="card">Loading job listing...</div>;
  }

  if (!job) {
    return (
      <div className="stack">
        {error && <div className="alert alert-error">{error}</div>}
        <Link to="/jobs" className="btn btn-secondary" style={{ width: 'fit-content', textDecoration: 'none' }}>
          <ArrowLeft size={14} /> Back to Jobs
        </Link>
      </div>
    );
  }

  return (
    <div className="stack">
      <div className="page-header">
        <div>
          <Link to="/jobs" className="form-hint" style={{ display: 'inline-flex', alignItems: 'center', gap: 4, marginBottom: 6 }}>
            <ArrowLeft size={13} /> Back to Jobs
          </Link>
          <h1>{job.title}</h1>
          <p className="page-subtitle">
            {job.company} &middot; {job.location} &middot; {job.employmentType.replace(/_/g, ' ')} &middot; {job.experienceLevel} ({job.minYearsExperience}+ yrs)
            {job.salaryRange ? ` · ${job.salaryRange}` : ''}
          </p>
        </div>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Role Description</h2>
          </div>
          <p style={{ color: 'var(--color-text-secondary)', whiteSpace: 'pre-line', marginBottom: 16 }}>
            {job.description}
          </p>

          <div className="form-label" style={{ marginBottom: 8 }}>Required Skills</div>
          <div className="tag-list">
            {job.requiredSkills.map((skill) => (
              <span key={skill.id} className="badge badge-blue">
                {skill.name}
              </span>
            ))}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Check Resume Compatibility</h2>
          </div>

          {resumes.length === 0 ? (
            <div className="empty-state">
              <strong>No resumes uploaded</strong>
              <p>
                <Link to="/resumes">Upload a PDF resume</Link> first to check your fit for this position.
              </p>
            </div>
          ) : (
            <div className="stack">
              <div className="form-group" style={{ marginBottom: 0 }}>
                <label className="form-label" htmlFor="job-match-resume">Select Resume</label>
                <select
                  id="job-match-resume"
                  className="form-select"
                  value={selectedResumeId}
                  onChange={(e) => setSelectedResumeId(e.target.value)}
                >
                  {resumes.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.title} ({r.skillCount} skills)
                    </option>
                  ))}
                </select>
              </div>

              <button
                type="button"
                className="btn btn-primary"
                onClick={handleCheckMatch}
                disabled={matching || !selectedResumeId}
              >
                <Target size={15} />
                <span>{matching ? 'Calculating Match...' : 'Calculate Match Score'}</span>
              </button>

              {matchResult && (
                <div style={{ borderTop: '1px solid var(--color-border)', paddingTop: 14 }} className="stack">
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <strong>Overall Match</strong>
                    <span className="badge badge-blue" style={{ fontSize: 13 }}>
                      {matchResult.matchPercentage}%
                    </span>
                  </div>
                  <div className="progress-bar-track">
                    <div className="progress-bar-fill" style={{ width: `${matchResult.matchPercentage}%` }} />
                  </div>
                  <div className="form-hint">
                    Skill overlap: {matchResult.skillMatchPercentage}%
                    {matchResult.aiFitScore !== null && ` · AI fit score: ${matchResult.aiFitScore}%`}
                  </div>

                  <div>
                    <div className="form-label" style={{ marginBottom: 6 }}>Matched Skills</div>
                    {matchResult.matchedSkills.length === 0 ? (
                      <span className="form-hint">None</span>
                    ) : (
                      <div className="tag-list">
                        {matchResult.matchedSkills.map((s) => (
                          <span key={s} className="badge badge-green">{s}</span>
                        ))}
                      </div>
                    )}
                  </div>

                  <div>
                    <div className="form-label" style={{ marginBottom: 6 }}>Missing Skills</div>
                    {matchResult.missingSkills.length === 0 ? (
                      <span className="form-hint">No missing required skills</span>
                    ) : (
                      <div className="tag-list">
                        {matchResult.missingSkills.map((s) => (
                          <span key={s} className="badge badge-red">{s}</span>
                        ))}
                      </div>
                    )}
                  </div>

                  {matchResult.recommendationNote && (
                    <div className="alert alert-info" style={{ marginBottom: 0 }}>
                      {matchResult.recommendationNote}
                    </div>
                  )}
                </div>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
