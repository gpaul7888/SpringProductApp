/**
 * FILE ROLE: Server-side Angular configuration extending app.config.ts.
 * WHY IT EXISTS: Adds provideServerRendering() with serverRoutes for the SSR build.
 * CONNECTIONS: Imported by src/main.server.ts; merges app.config.ts + app.routes.server.ts.
 */
import { mergeApplicationConfig, ApplicationConfig } from '@angular/core';
import { provideServerRendering, withRoutes } from '@angular/ssr';
import { appConfig } from './app.config';
import { serverRoutes } from './app.routes.server';

const serverConfig: ApplicationConfig = {
  providers: [
    provideServerRendering(withRoutes(serverRoutes))
  ]
};

export const config = mergeApplicationConfig(appConfig, serverConfig);
