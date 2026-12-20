/*
 * Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #1
 * Author: Görkem Bozkaya - 251805044
 * File: main.ts - Angular standalone application bootstrap entry point
 */
import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { AppComponent } from './app/app.component';

// Bootstrap the root standalone component with router and JWT interceptor providers
bootstrapApplication(AppComponent, appConfig)
  .catch((err) => console.error('Failed to bootstrap Angular application:', err));
