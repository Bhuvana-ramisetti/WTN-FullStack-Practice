
import React, { useEffect, useState } from 'react';
import {
  BookOpen, Plus, Edit3, Trash2, Search, UserCheck,
  X, ChevronLeft, ChevronRight
} from 'lucide-react';
import { courseApi, studentApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

export default function CoursesPage() {
  const { canWrite, isAdmin } = useAuth();

  const [courses, setCourses] = useState([]);
  const [students, setStudents] = useState([]);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  const [showCourseModal, setShowCourseModal] = useState(false);
  const [editingCourse, setEditingCourse] = useState(null);

  const [courseForm, setCourseForm] = useState({
    courseCode: '',
    courseName: '',
    department: 'Computer Science',
    credits: 4,
    instructor: '',
    description: '',
  });

  const [assignForm, setAssignForm] = useState({
    studentId: '',
    courseId: '',
  });

  const loadCourses = () => {
    setLoading(true);

    courseApi.getAll({
      search: search || undefined,
      page,
      size: 8,
    })
      .then((res) => {
        setCourses(res.data.content || []);
        setTotalPages(res.data.totalPages || 0);
      })
      .catch(() => setError('Course Service is currently unreachable.'))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadCourses();
  }, [page]);

  useEffect(() => {
    studentApi.getAll({ page: 0, size: 100 })
      .then((res) => setStudents(res.data.content || []))
      .catch(() => {});
  }, []);

  const openCreateModal = () => {
    setEditingCourse(null);

    setCourseForm({
      courseCode: '',
      courseName: '',
      department: 'Computer Science',
      credits: 4,
      instructor: '',
      description: '',
    });

    setShowCourseModal(true);
  };

  const openEditModal = (course) => {
    setEditingCourse(course);

    setCourseForm({
      courseCode: course.courseCode,
      courseName: course.courseName,
      department: course.department,
      credits: course.credits,
      instructor: course.instructor || '',
      description: course.description || '',
    });

    setShowCourseModal(true);
  };

  const handleSaveCourse = async (e) => {
    e.preventDefault();
    console.log("CREATE COURSE SUBMIT", courseForm);
    setError('');
    setMessage('');

    try {
      const payload = {
        ...courseForm,
        credits: parseInt(courseForm.credits, 10),

        // Preserve existing faculty assignment during edit.
        // New courses are created without faculty assignment.
        facultyUserId: editingCourse
          ? (editingCourse.facultyUserId || null)
          : null,
      };

      if (editingCourse) {
        await courseApi.update(editingCourse.id, payload);
        setMessage('Course updated successfully.');
      } else {
        await courseApi.create(payload);
        setMessage('Course created successfully.');
      }

      setShowCourseModal(false);
      loadCourses();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to save course.');
    }
  };

  const handleDelete = async (id, name) => {
    if (!window.confirm(`Delete course "${name}"?`)) return;

    try {
      await courseApi.delete(id);
      setMessage('Course deleted.');
      loadCourses();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to delete course.');
    }
  };

  const handleAssign = async (e) => {
    e.preventDefault();
    setError('');
    setMessage('');

    try {
      const res = await courseApi.assign({
        studentId: parseInt(assignForm.studentId, 10),
        courseId: parseInt(assignForm.courseId, 10),
      });

      setMessage(
        `Assigned "${res.data.courseCode}" to ${
          res.data.studentName || 'Student #' + res.data.studentId
        }.`
      );

      setAssignForm({ studentId: '', courseId: '' });
      loadCourses();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to assign course.');
    }
  };

  return (
    <div>
      {message && <div className="alert alert-success">{message}</div>}
      {error && <div className="alert alert-error">{error}</div>}

      {canWrite && (
        <div className="card">
          <div className="card-header">
            <h3 className="card-title" style={{
              display: 'flex',
              alignItems: 'center',
              gap: 8
            }}>
              <UserCheck size={18} color="var(--primary)" />
              Assign Course to Student
            </h3>
          </div>

          <div className="card-body">
            <form
              onSubmit={handleAssign}
              style={{
                display: 'flex',
                gap: 12,
                flexWrap: 'wrap',
                alignItems: 'flex-end'
              }}
            >
              <div className="form-group" style={{ flex: 1, minWidth: 220 }}>
                <label className="form-label">Select Student</label>
                <select
                  className="form-control"
                  value={assignForm.studentId}
                  onChange={(e) => setAssignForm({
                    ...assignForm,
                    studentId: e.target.value
                  })}
                  required
                >
                  <option value="">-- Choose Student --</option>
                  {students.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.studentCode} - {s.name} ({s.department})
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-group" style={{ flex: 1, minWidth: 220 }}>
                <label className="form-label">Select Course</label>
                <select
                  className="form-control"
                  value={assignForm.courseId}
                  onChange={(e) => setAssignForm({
                    ...assignForm,
                    courseId: e.target.value
                  })}
                  required
                >
                  <option value="">-- Choose Course --</option>
                  {courses.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.courseCode} - {c.courseName}
                    </option>
                  ))}
                </select>
              </div>

              <button type="submit" className="btn btn-primary">
                Assign Course
              </button>
            </form>
          </div>
        </div>
      )}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title" style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8
          }}>
            <BookOpen size={18} color="var(--primary)" />
            Course Catalog
          </h2>

          {canWrite && (
            <button
              className="btn btn-primary btn-sm"
              onClick={openCreateModal}
            >
              <Plus size={16} /> Add Course
            </button>
          )}
        </div>

        <div className="card-body" style={{
          borderBottom: '1px solid var(--border-color)',
          padding: '14px 22px'
        }}>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              setPage(0);
              loadCourses();
            }}
            className="search-toolbar"
          >
            <div className="search-input-wrap">
              <Search size={16} />
              <input
                className="form-control"
                placeholder="Search by course code, title, instructor, or department..."
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-secondary">
              Filter
            </button>
          </form>
        </div>

        <div className="table-wrapper">
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th>Course Name</th>
                <th>Department</th>
                <th>Instructor</th>
                <th>Credits</th>
                <th>Enrolled</th>
                {canWrite && <th>Actions</th>}
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan="7" style={{
                    textAlign: 'center',
                    padding: 26
                  }}>
                    Loading courses...
                  </td>
                </tr>
              ) : courses.length === 0 ? (
                <tr>
                  <td colSpan="7" style={{
                    textAlign: 'center',
                    padding: 26
                  }}>
                    No courses found.
                  </td>
                </tr>
              ) : (
                courses.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <span className="badge badge-indigo">
                        {c.courseCode}
                      </span>
                    </td>
                    <td style={{ fontWeight: 600 }}>{c.courseName}</td>
                    <td>{c.department}</td>
                    <td>{c.instructor}</td>
                    <td>{c.credits}</td>
                    <td>
                      <span className="badge badge-sky">
                        {c.enrolledStudentsCount} students
                      </span>
                    </td>

                    {canWrite && (
                      <td>
                        <div style={{ display: 'flex', gap: 6 }}>
                          <button
                            className="btn btn-secondary btn-sm"
                            onClick={() => openEditModal(c)}
                          >
                            <Edit3 size={14} />
                          </button>

                          {isAdmin && (
                            <button
                              className="btn btn-danger btn-sm"
                              onClick={() => handleDelete(c.id, c.courseName)}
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

        <div className="pagination-bar">
          <span>
            Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
          </span>

          <div style={{ display: 'flex', gap: 8 }}>
            <button
              className="btn btn-secondary btn-sm"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
            >
              <ChevronLeft size={15} /> Prev
            </button>

            <button
              className="btn btn-secondary btn-sm"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
            >
              Next <ChevronRight size={15} />
            </button>
          </div>
        </div>
      </div>

      {showCourseModal && (
        <div className="modal-backdrop">
          <div className="modal-box">
            <div className="card-header">
              <h3 className="card-title">
                {editingCourse ? 'Update Course' : 'Add New Course'}
              </h3>

              <button
                className="btn btn-secondary btn-sm"
                onClick={() => setShowCourseModal(false)}
              >
                <X size={16} />
              </button>
            </div>

            <form onSubmit={handleSaveCourse} className="card-body">
              <div className="form-grid">
                <div className="form-group">
                  <label className="form-label">Course Code *</label>
                  <input
                    className="form-control"
                    value={courseForm.courseCode}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      courseCode: e.target.value
                    })}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Credits *</label>
                  <input
                    type="number"
                    min="1"
                    max="10"
                    className="form-control"
                    value={courseForm.credits}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      credits: e.target.value
                    })}
                    required
                  />
                </div>

                <div className="form-group full">
                  <label className="form-label">Course Name *</label>
                  <input
                    className="form-control"
                    value={courseForm.courseName}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      courseName: e.target.value
                    })}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Department *</label>
                  <input
                    className="form-control"
                    value={courseForm.department}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      department: e.target.value
                    })}
                    required
                  />
                </div>

                <div className="form-group">
                  <label className="form-label">Instructor</label>
                  <input
                    className="form-control"
                    value={courseForm.instructor}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      instructor: e.target.value
                    })}
                  />
                </div>

                <div className="form-group full">
                  <label className="form-label">Description</label>
                  <textarea
                    rows="2"
                    className="form-control"
                    value={courseForm.description}
                    onChange={(e) => setCourseForm({
                      ...courseForm,
                      description: e.target.value
                    })}
                  />
                </div>
              </div>

              <div style={{
                display: 'flex',
                justifyContent: 'flex-end',
                gap: 10,
                marginTop: 20
              }}>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setShowCourseModal(false)}
                >
                  Cancel
                </button>

                <button type="submit" className="btn btn-primary">
                  {editingCourse ? 'Update' : 'Create Course'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
