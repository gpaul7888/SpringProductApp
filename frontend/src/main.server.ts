/**
 * FILE ROLE: Server-side entry point used by Angular's SSR build pipeline.
 * WHY IT EXISTS: Required by angular.json (`server` entry) to bootstrap `App`
 * with server providers; routes still render client-side per app.routes.server.ts.
 * CONNECTIONS: Imports app/app.ts and app/app.config.server.ts; consumed by src/server.ts.
 */
import { BootstrapContext, bootstrapApplication } from '@angular/platform-browser';
import { App } from './app/app';
import { config } from './app/app.config.server';

const bootstrap = (context: BootstrapContext) =>
    bootstrapApplication(App, config, context);

export default bootstrap;
