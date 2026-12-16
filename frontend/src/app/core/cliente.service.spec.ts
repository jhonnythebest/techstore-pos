import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { API_URL } from './api.config';
import { ClienteService } from './cliente.service';

/** El endpoint RENIEC es un proxy del backend: GET /api/reniec/dni?numero=<dni>. */
describe('ClienteService - buscarReniec', () => {
  let api: ClienteService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(ClienteService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('consulta GET /api/reniec/dni con el numero de DNI como query param', () => {
    api.buscarReniec('46027897').subscribe();
    const req = httpMock.expectOne({ method: 'GET', url: `${API_URL}/reniec/dni?numero=46027897` });
    req.flush({
      firstName: 'ROXANA KARINA',
      firstLastName: 'DELGADO',
      secondLastName: 'HUAMANI',
      fullName: 'DELGADO HUAMANI ROXANA KARINA',
      documentNumber: '46027897',
    });
  });

  it('codifica el DNI en la URL', () => {
    api.buscarReniec('12345678').subscribe();
    httpMock.expectOne({ method: 'GET', url: `${API_URL}/reniec/dni?numero=12345678` }).flush({
      firstName: 'X',
      firstLastName: 'Y',
      secondLastName: 'Z',
      fullName: 'Y Z X',
      documentNumber: '12345678',
    });
  });
});
