import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from './api.config';
import { DashboardResumen } from './models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  obtenerResumen(): Observable<DashboardResumen> {
    return this.http.get<DashboardResumen>(`${API_URL}/dashboard`);
  }
}
