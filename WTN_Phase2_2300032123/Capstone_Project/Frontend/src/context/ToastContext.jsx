import { createContext, useContext, useState, useCallback } from 'react';
import { CheckCircle2, AlertCircle, Info, X } from 'lucide-react';

const ToastContext = createContext(null);

export const ToastProvider = ({ children }) => {
  const [toasts, setToasts] = useState([]);

  const showToast = useCallback((message, type = 'info') => {
    const id = Date.now() + Math.random();
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4000);
  }, []);

  const dismiss = (id) => setToasts((prev) => prev.filter((t) => t.id !== id));

  return (
    <ToastContext.Provider value={{ showToast }}>
      {children}
      <div className="toast-stack">
        {toasts.map((t) => (
          <div key={t.id} className={`ems-toast ${t.type}`}>
            {t.type === 'success' && <CheckCircle2 size={18} color="#059669" className="flex-shrink-0 mt-1" />}
            {t.type === 'error' && <AlertCircle size={18} color="#dc2626" className="flex-shrink-0 mt-1" />}
            {t.type === 'info' && <Info size={18} color="#2563eb" className="flex-shrink-0 mt-1" />}
            <div className="flex-grow-1" style={{ lineHeight: 1.4 }}>{t.message}</div>
            <button onClick={() => dismiss(t.id)} className="btn btn-sm p-0 border-0 text-muted">
              <X size={15} />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
};

export const useToast = () => useContext(ToastContext);
