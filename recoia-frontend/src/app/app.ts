import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';

/** Root component: only shows the page chosen by the router (see app.routes.ts). */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  template: '<router-outlet />'
})
export class App {}
