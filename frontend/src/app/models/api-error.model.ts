/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: api-error.model.ts - Structured HTTP error extractor for 400, 401, 403, 404, 409, and 422 banners
 */
import { HttpErrorResponse } from '@angular/common/http';

export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

/**
 * Formats an HttpErrorResponse into a clear English banner message preserving HTTP status context.
 */
export function formatHttpError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'Cannot reach the backend API at http://localhost:8080. Ensure the Spring Boot server is running.';
    }
    const body = err.error as Partial<ApiErrorResponse> | null;
    const serverMessage = body?.message || err.statusText || 'Request failed';
    return `HTTP ${err.status}: ${serverMessage}`;
  }
  return 'An unexpected client error occurred.';
}
