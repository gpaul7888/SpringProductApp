/**
 * FILE ROLE: Express server entry generated for @angular/ssr (production SSR mode).
 * WHY IT EXISTS: Serves compiled browser assets from ../browser and hands HTML
 * requests to AngularNodeAppEngine. Note: unlike `ng serve` (proxy.conf.json),
 * this server does not proxy /api requests to api-gateway (:8090).
 * CONNECTIONS: Configured in angular.json (`ssr.entry`); uses src/main.server.ts.
 */
import {
  AngularNodeAppEngine,
  createNodeRequestHandler,
  isMainModule,
  writeResponseToNodeResponse,
} from '@angular/ssr/node';
import express from 'express';
import http from 'node:http';
import https from 'node:https';
import { join } from 'node:path';

const browserDistFolder = join(import.meta.dirname, '../browser');

const app = express();
const angularApp = new AngularNodeAppEngine();
// Target API gateway URL for SSR/production Express deployments (matches proxy.conf.json default).
const apiGatewayUrl = new URL(process.env['API_GATEWAY_URL'] || 'http://localhost:8090');

// Reverse-proxy /api/** requests to api-gateway so production SSR serves API calls same-origin.
app.use('/api', (req, res) => {
  const client = apiGatewayUrl.protocol === 'https:' ? https : http;
  const targetPath = `${apiGatewayUrl.pathname.replace(/\/$/, '')}${req.originalUrl}`;
  const proxyReq = client.request(
    {
      protocol: apiGatewayUrl.protocol,
      hostname: apiGatewayUrl.hostname,
      port: apiGatewayUrl.port || (apiGatewayUrl.protocol === 'https:' ? 443 : 80),
      method: req.method,
      path: targetPath,
      headers: { ...req.headers, host: apiGatewayUrl.host },
    },
    (proxyRes) => {
      res.writeHead(proxyRes.statusCode || 502, proxyRes.headers);
      proxyRes.pipe(res, { end: true });
    },
  );
  proxyReq.on('error', () => {
    if (!res.headersSent) {
      res.status(502).type('application/problem+json').send({
        title: 'Bad Gateway',
        status: 502,
        detail: 'API gateway is unreachable.',
      });
    }
  });
  req.pipe(proxyReq, { end: true });
});

/**
 * Example Express Rest API endpoints can be defined here.
 * Uncomment and define endpoints as necessary.
 *
 * Example:
 * ```ts
 * app.get('/api/{*splat}', (req, res) => {
 *   // Handle API request
 * });
 * ```
 */

/**
 * Serve static files from /browser
 */
app.use(
  express.static(browserDistFolder, {
    maxAge: '1y',
    index: false,
    redirect: false,
  }),
);

/**
 * Handle all other requests by rendering the Angular application.
 */
app.use((req, res, next) => {
  angularApp
    .handle(req)
    .then((response) =>
      response ? writeResponseToNodeResponse(response, res) : next(),
    )
    .catch(next);
});

/**
 * Start the server if this module is the main entry point, or it is ran via PM2.
 * The server listens on the port defined by the `PORT` environment variable, or defaults to 4000.
 */
if (isMainModule(import.meta.url) || process.env['pm_id']) {
  const port = process.env['PORT'] || 4000;
  app.listen(port, (error) => {
    if (error) {
      throw error;
    }

    console.log(`Node Express server listening on http://localhost:${port}`);
  });
}

/**
 * Request handler used by the Angular CLI (for dev-server and during build) or Firebase Cloud Functions.
 */
export const reqHandler = createNodeRequestHandler(app);
