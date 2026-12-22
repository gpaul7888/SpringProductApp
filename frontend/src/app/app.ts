/**
 * FILE ROLE: Root layout component (<app-root>).
 * WHY IT EXISTS: Hosts the persistent header and <router-outlet /> while staying
 * thin — session state is delegated to AuthService signals.
 *
 * CONNECTIONS: Mounted by src/main.ts; renders app.html + app.css; injects
 * core/auth/auth.service.ts; tested by app.spec.ts.
 */
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  templateUrl: './app.html',
  styleUrl: './app.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  protected readonly auth = inject(AuthService);
}
