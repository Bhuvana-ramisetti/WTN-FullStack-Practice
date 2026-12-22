
import React, { useEffect, useState } from 'react';
import { courseApi, studentApi } from '../api/apiClient';
import { useAuth } from '../context/AuthContext';

const MAX_FILE_SIZE = 10 * 1024 * 1024;

// Faculty course response uses id.
// Student enrollment response uses courseId.
const getActualCourseId = (course) => {
  return course.courseId ?? course.course?.id ?? course.id ?? null;
};

export default function SubjectMaterialsPage() {
  const { user } = useAuth();

  const [courses, setCourses] = useState([]);
  const [materials, setMaterials] = useState({});
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [uploading, setUploading] = useState(null);

  useEffect(() => {
    if (user) {
      loadCourses();
    }
  }, [user]);

  const loadCourses = async () => {
    try {
      setLoading(true);
      setMessage('');

      let response;

      if (user?.role === 'STUDENT') {
        const studentResponse = await studentApi.getByEmail(user.email);
        const studentId = studentResponse.data.id;
        response = await courseApi.getByStudent(studentId);
      } else if (user?.role === 'FACULTY') {
        response = await courseApi.getFacultyCourses();
      } else {
        setCourses([]);
        setMaterials({});
        return;
      }

      const data = response.data;
      const courseList = Array.isArray(data) ? data : data.content || [];

      console.log('COURSE ID MAPPING:', courseList.map(course => ({
        id: course.id,
        courseId: course.courseId,
        actualCourseId: getActualCourseId(course),
        courseName: course.courseName
      })));

      setCourses(courseList);

      const materialResults = await Promise.all(
        courseList.map(async course => {
          const courseId = getActualCourseId(course);

          if (!courseId) {
            console.error('Actual course ID missing:', course);
            return [null, []];
          }

          try {
            const result = await courseApi.getMaterials(courseId);
            return [courseId, result.data || []];
          } catch (error) {
            console.error(
              `Unable to load materials for course ${courseId}`,
              error
            );
            return [courseId, []];
          }
        })
      );

      setMaterials(
        Object.fromEntries(
          materialResults.filter(([id]) => id !== null)
        )
      );

    } catch (error) {
      console.error('Subject materials loading error:', error);
      setMessage(
        error.response?.data?.message ||
        'Unable to load subject materials.'
      );
    } finally {
      setLoading(false);
    }
  };

  const handleUpload = async (courseId, file) => {
    if (!file || !courseId) return;

    setMessage('');

    if (!file.name.toLowerCase().endsWith('.pdf')) {
      setMessage('Please select a PDF file only.');
      return;
    }

    if (file.size === 0) {
      setMessage('Selected PDF is empty. Please choose a valid PDF file.');
      return;
    }

    if (file.size > MAX_FILE_SIZE) {
      setMessage('Maximum allowed PDF file size is 10 MB.');
      return;
    }

    const formData = new FormData();
    formData.append('file', file);

    try {
      setUploading(courseId);

      await courseApi.uploadMaterial(courseId, formData);

      setMessage('PDF uploaded successfully.');

      const result = await courseApi.getMaterials(courseId);

      setMaterials(previous => ({
        ...previous,
        [courseId]: result.data || []
      }));

    } catch (error) {
      console.error('PDF upload error:', error);
      setMessage(
        error.response?.data?.message ||
        'PDF upload failed. Please try again.'
      );
    } finally {
      setUploading(null);
    }
  };

  const handleDownload = async (materialId, filename) => {
    try {
      const response = await courseApi.downloadMaterial(materialId);

      const blob = new Blob([response.data], {
        type: 'application/pdf'
      });

      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');

      link.href = url;
      link.download = filename || 'material.pdf';

      document.body.appendChild(link);
      link.click();
      link.remove();

      window.URL.revokeObjectURL(url);

    } catch (error) {
      console.error('PDF download error:', error);
      setMessage('Unable to download PDF. Please try again.');
    }
  };

  if (loading) {
    return <p>Loading subject materials...</p>;
  }

  return (
    <div style={{ padding: '24px' }}>
      <h2>Subject Materials</h2>

      <p>View and share PDF materials for your subjects.</p>

      {message && (
        <p
          role="alert"
          style={{
            padding: '12px',
            marginBottom: '16px',
            borderRadius: '6px',
            background: '#eef2ff',
            color: '#1e3a8a'
          }}
        >
          {message}
        </p>
      )}

      {courses.length === 0 && (
        <p>No subjects available.</p>
      )}

      {courses.map(course => {
        const courseId = getActualCourseId(course);
        const courseMaterials = courseId
          ? materials[courseId] || []
          : [];

        return (
          <div
            key={course.id ?? courseId}
            style={{
              border: '1px solid #ddd',
              borderRadius: '8px',
              padding: '18px',
              marginBottom: '18px'
            }}
          >
            <h3>
              {course.courseName ||
                course.name ||
                course.title ||
                'Course'}
            </h3>

            <p>Course Code: {course.courseCode || 'N/A'}</p>

            {courseId ? (
              <p style={{ color: 'green', fontSize: '13px' }}>
                Actual Course ID: {courseId}
              </p>
            ) : (
              <p style={{ color: 'red' }}>
                Actual course ID is missing.
              </p>
            )}

            {['STUDENT', 'FACULTY'].includes(user?.role) && (
              <div style={{ marginBottom: '18px' }}>
                <label>
                  <strong>Upload PDF:</strong>
                </label>

                <br />

                <input
                  type="file"
                  accept=".pdf,application/pdf"
                  disabled={!courseId || uploading === courseId}
                  onChange={e => {
                    const file = e.target.files[0];
                    handleUpload(courseId, file);
                    e.target.value = '';
                  }}
                />

                <p style={{ fontSize: '13px', color: '#666' }}>
                  Allowed format: PDF | Maximum file size: 10 MB
                </p>

                {uploading === courseId && (
                  <p>Uploading PDF... Please wait.</p>
                )}
              </div>
            )}

            <h4>Uploaded Materials</h4>

            {courseMaterials.length === 0 ? (
              <p>No materials uploaded yet.</p>
            ) : (
              courseMaterials.map(item => (
                <div
                  key={item.id}
                  style={{
                    padding: '10px',
                    marginBottom: '8px',
                    border: '1px solid #eee',
                    borderRadius: '6px',
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    gap: '10px',
                    flexWrap: 'wrap'
                  }}
                >
                  <span>
                    📄 {item.originalFilename}
                    <br />
                    <small>
                      Uploaded by: {item.uploadedByEmail}
                    </small>
                    <br />
                    <small>
                      File size: {
                        (item.fileSize / (1024 * 1024)).toFixed(2)
                      } MB
                    </small>
                  </span>

                  <button
                    type="button"
                    onClick={() =>
                      handleDownload(item.id, item.originalFilename)
                    }
                  >
                    Download PDF
                  </button>
                </div>
              ))
            )}
          </div>
        );
      })}
    </div>
  );
}
