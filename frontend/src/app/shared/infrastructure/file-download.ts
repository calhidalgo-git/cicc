import { HttpErrorResponse } from '@angular/common/http';

/**
 * Saves a file that came from the API as a blob. A plain `<a href>` cannot be used because
 * the request needs the bearer token.
 */
export function saveBlob(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  link.style.display = 'none';
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 0);
}

/**
 * The `detail` of an RFC 9457 problem, already translated by the API, or null. A problem that
 * came as a blob (because the request asked for one) has to be read with {@link problemDetailFromBlob}.
 */
export function problemDetail(error: HttpErrorResponse): string | null {
  const body = error.error as { detail?: unknown } | null;
  return typeof body?.detail === 'string' && body.detail.trim() ? body.detail : null;
}

/** Same as {@link problemDetail}, for a request made with `responseType: 'blob'`. */
export async function problemDetailFromBlob(error: HttpErrorResponse): Promise<string | null> {
  if (!(error.error instanceof Blob)) return problemDetail(error);
  try {
    const body = JSON.parse(await error.error.text()) as { detail?: unknown };
    return typeof body.detail === 'string' && body.detail.trim() ? body.detail : null;
  } catch {
    return null;
  }
}
