/**
 * FILE ROLE: Browser entry point for the Angular application.
 * WHY IT EXISTS: Boots the standalone root component `App` with `appConfig`
 * (routing + HttpClient + auth interceptor) into <app-root> in src/index.html.
 * CONNECTIONS: Imports app/app.ts and app/app.config.ts.
 */
import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';

bootstrapApplication(App, appConfig)
  .catch((err) => console.error(err));
