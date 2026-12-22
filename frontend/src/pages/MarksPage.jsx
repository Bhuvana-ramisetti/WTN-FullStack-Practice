
import React, { useEffect, useState } from 'react';
import { Award, Plus, Edit3, Trash2, X, Calculator } from 'lucide-react';
import { courseApi, marksApi, studentApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function MarksPage() {
  const { canWrite, isAdmin } = useAuth();

  const [marks, setMarks] = useState([]);
  const [students, setStudents] = useState([]);
  const [courses, setCourses] = useState([]);
  const [selectedStudentId, setSelectedStudentId] = useState('');
  const [summary, setSummary] = useState(null);
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [showModal, setShowModal] = useState(false);
  const [editingMark, setEditingMark] = useState(null);

  const [form, setForm] = useState({
    studentId: '',
    courseId: '',
    courseName: '',
    examType: 'FINAL',
    marksObtained: '',
    maxMarks: 100,
    remarks: ''
  });

  // Load students and courses
  useEffect(() => {
    studentApi.getAll({ page: 0, size: 100 })
      .then((res) => {
        setStudents(res.data.content || []);
      })
      .catch(() => {
        setError('Unable to load students.');
      });

    courseApi.getAll({ page: 0, size: 100 })
      .then((res) => {
        setCourses(res.data.content || []);
      })
      .catch(() => {
        setError('Unable to load courses.');
      });
  }, []);

  // Load subject-wise examination marks
  const loadMarks = () => {
    setLoading(true);
    setError('');

    marksApi.getAll({
      studentId: selectedStudentId || undefined,
      status: statusFilter || undefined,
      page: 0,
      size: 25
    })
      .then((res) => {
        setMarks(res.data.content || []);
      })
      .catch(() => {
        setMarks([]);
        setError('Marks Service is currently unreachable.');
      })
      .finally(() => {
        setLoading(false);
      });
  };

  useEffect(() => {
    loadMarks();

    if (selectedStudentId) {
      marksApi.getStudentSummary(selectedStudentId)
        .then((res) => setSummary(res.data))
        .catch(() => setSummary(null));
    } else {
      setSummary(null);
    }
  }, [selectedStudentId, statusFilter]);

  // Overall marks saved in Student List
  const overallStudents = students.filter((student) => {
    if (!selectedStudentId) return true;
    return String(student.id) === String(selectedStudentId);
  });

  const getOverallStatus = (student) => {
    if (
      student.marks === null ||
      student.marks === undefined ||
      student.marks === ''
    ) {
      return 'PENDING';
    }

    return Number(student.marks) >= 40 ? 'PASS' : 'FAIL';
  };

  const openAdd = () => {
    setEditingMark(null);

    setForm({
      studentId: selectedStudentId || (students[0]?.id || ''),
      courseId: courses[0]?.id || '',
      courseName: courses[0]?.courseName || '',
      examType: 'FINAL',
      marksObtained: '',
      maxMarks: 100,
      remarks: ''
    });

    setShowModal(true);
  };

  const openEdit = (mark) => {
    setEditingMark(mark);

    setForm({
      studentId: mark.studentId,
      courseId: mark.courseId,
      courseName: mark.courseName,
      examType: mark.examType,
      marksObtained: mark.marksObtained,
      maxMarks: mark.maxMarks,
      remarks: mark.remarks || ''
    });

    setShowModal(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    const chosenCourse = courses.find(
      (course) => String(course.id) === String(form.courseId)
    );

    const obtained = Number(form.marksObtained);
    const maximum = Number(form.maxMarks);

    if (
      !form.studentId ||
      !form.courseId ||
      !Number.isFinite(obtained) ||
      !Number.isFinite(maximum) ||
      maximum <= 0 ||
      obtained < 0 ||
      obtained > maximum
    ) {
      setError('Please enter valid marks and maximum marks.');
      return;
    }

    const payload = {
      studentId: Number(form.studentId),
      courseId: Number(form.courseId),
      courseName: chosenCourse
        ? chosenCourse.courseName
        : form.courseName,
      examType: form.examType,
      marksObtained: obtained,
      maxMarks: maximum,
      remarks: form.remarks
    };

    try {
      if (editingMark) {
        await marksApi.update(editingMark.id, payload);
        setMessage('Marks updated successfully.');
      } else {
        await marksApi.create(payload);
        setMessage('Marks recorded successfully.');
      }

      setShowModal(false);
      loadMarks();

      if (selectedStudentId) {
        marksApi.getStudentSummary(selectedStudentId)
          .then((res) => setSummary(res.data))
          .catch(() => setSummary(null));
      }
    } catch (err) {
      setError(
        err.response?.data?.message || 'Failed to save marks.'
      );
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Delete this marks record?')) return;

    try {
      await marksApi.delete(id);
      setMessage('Marks deleted successfully.');
      loadMarks();

      if (selectedStudentId) {
        marksApi.getStudentSummary(selectedStudentId)
          .then((res) => setSummary(res.data))
          .catch(() => setSummary(null));
      }
    } catch (err) {
      setError('Delete failed.');
    }
  };

  const studentNameById = (id) => {
    const found = students.find(
      (student) => String(student.id) === String(id)
    );

    if (found) {
      return found.name + ' (' + found.studentCode + ')';
    }

    return 'Student #' + id;
  };

  const noMarksUploaded = !loading && marks.length === 0;

  return (
    <div>
      {message && (
        <div className="alert alert-success">{message}</div>
      )}

      {error && (
        <div className="alert alert-error">{error}</div>
      )}

      {/* Overall marks from Student List */}
      <div className="card" style={{ marginBottom: 20 }}>
        <div className="card-header">
          <h2 className="card-title">
            Overall Student Marks
          </h2>
        </div>

        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Student</th>
                <th>Student Code</th>
                <th>Department</th>
                <th>Overall Marks</th>
                <th>Status</th>
              </tr>
            </thead>

            <tbody>
              {overallStudents.length === 0 ? (
                <tr>
                  <td colSpan="5" style={{ textAlign: 'center' }}>
                    No students found.
                  </td>
                </tr>
              ) : (
                overallStudents.map((student) => {
                  const hasMarks =
                    student.marks !== null &&
                    student.marks !== undefined &&
                    student.marks !== '';

                  const percentage = Number(student.marks);
                  const status = getOverallStatus(student);

                  return (
                    <tr key={student.id}>
                      <td>{student.name}</td>
                      <td>{student.studentCode}</td>
                      <td>{student.department || '-'}</td>

                      <td style={{ fontWeight: 700 }}>
                        {hasMarks ? `${percentage}%` : 'Not entered'}
                      </td>

                      <td>
                        <span
                          className={
                            'badge ' +
                            (status === 'PASS'
                              ? 'badge-emerald'
                              : status === 'FAIL'
                                ? 'badge-rose'
                                : 'badge-amber')
                          }
                        >
                          {status}
                        </span>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Subject-wise computed report card */}
      {summary && Number(summary.totalSubjects) > 0 && (
        <div className="card" style={{ marginBottom: 20 }}>
          <div className="card-header">
            <h3
              className="card-title"
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 8
              }}
            >
              <Calculator size={18} color="var(--primary)" />
              Computed Report Card: {summary.studentName}
            </h3>

            <span
              className={
                'badge ' +
                (summary.overallStatus === 'PASS'
                  ? 'badge-emerald'
                  : 'badge-rose')
              }
            >
              {summary.overallStatus}
            </span>
          </div>

          <div className="card-body">
            <div className="stats-grid" style={{ marginBottom: 0 }}>
              <div className="stat-card">
                <div className="stat-label">Subjects</div>
                <div className="stat-value">
                  {summary.totalSubjects}
                </div>
              </div>

              <div className="stat-card">
                <div className="stat-label">Total Score</div>
                <div className="stat-value">
                  {summary.totalMarks} / {summary.totalMaxMarks}
                </div>
              </div>

              <div className="stat-card">
                <div className="stat-label">Average Marks</div>
                <div className="stat-value">
                  {summary.averageMarks}
                </div>
              </div>

              <div className="stat-card">
                <div className="stat-label">Overall Grade</div>
                <div className="stat-value">
                  {summary.overallGrade} ({summary.overallPercentage}%)
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Subject-wise examination marks */}
      <div className="card">
        <div className="card-header">
          <h2
            className="card-title"
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 8
            }}
          >
            <Award size={18} color="var(--primary)" />
            Examination Marks &amp; Results
          </h2>

          {canWrite && (
            <button
              className="btn btn-primary btn-sm"
              onClick={openAdd}
            >
              <Plus size={16} /> Add Marks
            </button>
          )}
        </div>

        <div
          className="card-body"
          style={{
            borderBottom: '1px solid var(--border-color)',
            padding: '14px 22px'
          }}
        >
          <div className="search-toolbar">
            <select
              className="form-control"
              style={{ maxWidth: 320 }}
              value={selectedStudentId}
              onChange={(e) => setSelectedStudentId(e.target.value)}
            >
              <option value="">
                All Students
              </option>

              {students.map((student) => (
                <option key={student.id} value={student.id}>
                  {student.studentCode} - {student.name}
                </option>
              ))}
            </select>

            <select
              className="form-control"
              style={{ maxWidth: 180 }}
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
            >
              <option value="">All Statuses</option>
              <option value="PASS">PASS Only</option>
              <option value="FAIL">FAIL Only</option>
            </select>
          </div>
        </div>

        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Student</th>
                <th>Course</th>
                <th>Exam</th>
                <th>Marks</th>
                <th>Percentage</th>
                <th>Grade</th>
                <th>Status</th>
                {canWrite && <th>Actions</th>}
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td
                    colSpan={canWrite ? 8 : 7}
                    style={{ textAlign: 'center', padding: 26 }}
                  >
                    Loading marks...
                  </td>
                </tr>
              ) : noMarksUploaded ? (
                <tr>
                  <td
                    colSpan={canWrite ? 8 : 7}
                    style={{
                      textAlign: 'center',
                      padding: 35,
                      fontWeight: 600
                    }}
                  >
                    Marks Not Uploaded
                  </td>
                </tr>
              ) : (
                marks.map((mark) => (
                  <tr key={mark.id}>
                    <td style={{ fontWeight: 600 }}>
                      {studentNameById(mark.studentId)}
                    </td>

                    <td>{mark.courseName}</td>

                    <td>
                      <span className="badge badge-sky">
                        {mark.examType}
                      </span>
                    </td>

                    <td style={{ fontWeight: 700 }}>
                      {mark.marksObtained} / {mark.maxMarks}
                    </td>

                    <td>{mark.percentage}%</td>

                    <td>
                      <span className="badge badge-indigo">
                        {mark.grade}
                      </span>
                    </td>

                    <td>
                      <span
                        className={
                          'badge ' +
                          (mark.status === 'PASS'
                            ? 'badge-emerald'
                            : 'badge-rose')
                        }
                      >
                        {mark.status}
                      </span>
                    </td>

                    {canWrite && (
                      <td>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => openEdit(mark)}
                          >
                            <Edit3 size={14} />
                          </button>

                          {isAdmin && (
                            <button
                              className="btn btn-danger btn-sm"
                              onClick={() => handleDelete(mark.id)}
                            >
                              <Trash2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Add/Edit marks modal */}
      {showModal && (
        <div className="modal-backdrop">
          <div className="modal-box">
            <div className="card-header">
              <h3 className="card-title">
                {editingMark ? 'Update Marks' : 'Record Student Marks'}
              </h3>

              <button
                className="btn btn-secondary btn-sm"
                onClick={() => setShowModal(false)}
              >
                <X size={16} />
              </button>
            </div>

            <form onSubmit={handleSave} className="card-body">
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Student *</label>

                  <select
                    className="form-control"
                    value={form.studentId}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        studentId: e.target.value
                      })
                    }
                    required
                  >
                    <option value="">Select Student</option>

                    {students.map((student) => (
                      <option key={student.id} value={student.id}>
                        {student.name} ({student.studentCode})
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Course *</label>

                  <select
                    className="form-control"
                    value={form.courseId}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        courseId: e.target.value
                      })
                    }
                    required
                  >
                    <option value="">Select Course</option>

                    {courses.map((course) => (
                      <option key={course.id} value={course.id}>
                        {course.courseCode} - {course.courseName}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Exam Type *</label>

                  <select
                    className="form-control"
                    value={form.examType}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        examType: e.target.value
                      })
                    }
                  >
                    <option value="FINAL">FINAL</option>
                    <option value="MIDTERM">MIDTERM</option>
                    <option value="LAB">LAB</option>
                    <option value="QUIZ">QUIZ</option>
                  </select>
                </div>

                <div className="form-group">
                  <label className="form-label">Marks Obtained *</label>

                  <input
                    type="number"
                    step="0.1"
                    min="0"
                    className="form-control"
                    value={form.marksObtained}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        marksObtained: e.target.value
                      })
                    }
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Maximum Marks *</label>

                  <input
                    type="number"
                    step="0.1"
                    min="1"
                    className="form-control"
                    value={form.maxMarks}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        maxMarks: e.target.value
                      })
                    }
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Remarks</label>

                  <input
                    className="form-control"
                    value={form.remarks}
                    onChange={(e) =>
                      setForm({
                        ...form,
                        remarks: e.target.value
                      })
                    }
                    placeholder="Optional feedback"
                  />
                </div>
              </div>

              <div
                style={{
                  display: 'flex',
                  justifyContent: 'flex-end',
                  gap: 10,
                  marginTop: 20
                }}
              >
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowModal(false)}
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  className="btn btn-primary"
                >
                  {editingMark ? 'Update Marks' : 'Save Marks'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
