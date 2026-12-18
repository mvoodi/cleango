import { useEffect, useRef, useState } from 'react';
import { FileText, ImagePlus, Loader2, RefreshCw } from 'lucide-react';
import { filesApi } from '@/api/account';
import { session } from '@/auth/session';
import type { FileCategory } from '@/api/types';

/** Loads a private file with the token and shows it; public files use a plain URL. */
export function useFileUrl(fileId: string | undefined, isPublic = false): string | undefined {
  const [url, setUrl] = useState<string>();
  useEffect(() => {
    if (!fileId) {
      setUrl(undefined);
      return undefined;
    }
    if (isPublic) {
      setUrl(filesApi.publicUrl(fileId));
      return undefined;
    }
    let objectUrl: string | undefined;
    let cancelled = false;
    fetch(`/api/files/${fileId}`, { headers: { Authorization: `Bearer ${session.tokens?.accessToken ?? ''}` } })
      .then((response) => (response.ok ? response.blob() : Promise.reject(new Error(String(response.status)))))
      .then((blob) => {
        if (!cancelled) {
          objectUrl = URL.createObjectURL(blob);
          setUrl(objectUrl);
        }
      })
      .catch(() => setUrl(undefined));
    return () => {
      cancelled = true;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [fileId, isPublic]);
  return url;
}

export function FileImage({ fileId, alt, isPublic, className, zoomable }: {
  fileId?: string; alt: string; isPublic?: boolean; className?: string; zoomable?: boolean;
}) {
  const url = useFileUrl(fileId, isPublic);
  if (!url) return <div className={`${className ?? ''} file-placeholder`} />;
  const image = <img src={url} alt={alt} className={className} />;
  return zoomable ? <a href={url} target="_blank" rel="noreferrer" className="file-zoom">{image}</a> : image;
}

/** A link to a private document (PDF or picture) that opens it in a new tab. */
export function FileLink({ fileId, label }: { fileId: string; label: string }) {
  const url = useFileUrl(fileId);
  return url
    ? <a href={url} target="_blank" rel="noreferrer" className="row"><FileText size={16} aria-hidden /> {label}</a>
    : <span className="muted row"><FileText size={16} aria-hidden /> {label}</span>;
}

/**
 * A drop zone for one picture: uploads at once and returns the file id. Shows the picture so
 * the person can check that the photo is readable.
 */
export function FileUpload({ label, hint, category, value, onChange, error, accept = 'image/jpeg,image/png,image/webp' }: {
  label: string; hint?: string; category: FileCategory; value?: string; onChange: (fileId: string) => void;
  error?: string; accept?: string;
}) {
  const input = useRef<HTMLInputElement>(null);
  const [preview, setPreview] = useState<string>();
  const [fileName, setFileName] = useState<string>();
  const [uploading, setUploading] = useState(false);
  const [uploadError, setUploadError] = useState<string>();
  const [dragging, setDragging] = useState(false);

  useEffect(() => () => {
    if (preview) URL.revokeObjectURL(preview);
  }, [preview]);

  async function handle(file: File | undefined) {
    if (!file) return;
    setUploadError(undefined);
    setUploading(true);
    try {
      const uploaded = await filesApi.upload(file, category);
      setFileName(file.name);
      setPreview(file.type.startsWith('image/') ? URL.createObjectURL(file) : undefined);
      onChange(uploaded.id);
    } catch (problem) {
      setUploadError(problem instanceof Error ? problem.message : 'Не удалось загрузить файл');
    } finally {
      setUploading(false);
    }
  }

  const shownError = uploadError ?? error;
  return (
    <div className={`upload ${shownError ? 'upload--error' : ''}`}>
      <span className="field__label">{label}</span>
      <button
        type="button"
        className={`upload__zone ${dragging ? 'is-dragging' : ''} ${value ? 'has-file' : ''}`}
        onClick={() => input.current?.click()}
        onDragOver={(event) => { event.preventDefault(); setDragging(true); }}
        onDragLeave={() => setDragging(false)}
        onDrop={(event) => { event.preventDefault(); setDragging(false); void handle(event.dataTransfer.files[0]); }}
      >
        {preview && <img src={preview} alt="" className="upload__preview" />}
        <span className="upload__text">
          {uploading ? <Loader2 size={18} className="spin" /> : value ? <RefreshCw size={18} /> : <ImagePlus size={18} />}
          {value ? (fileName ?? 'Файл загружен') : 'Выберите или перетащите файл'}
        </span>
      </button>
      <input ref={input} type="file" accept={accept} hidden onChange={(event) => void handle(event.target.files?.[0])} />
      {(shownError || hint) && <p className={shownError ? 'field__error' : 'field__hint'}>{shownError ?? hint}</p>}
    </div>
  );
}
