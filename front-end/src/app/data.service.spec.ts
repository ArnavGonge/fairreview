import { TestBed } from '@angular/core/testing';

import { DataService } from './data.service';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';

describe('DataService', () => {
  let service: DataService;

  beforeEach(async() => {
    await TestBed.configureTestingModule({
      providers:[provideHttpClient(),provideHttpClientTesting()]
    }).compileComponents();
    service = TestBed.inject(DataService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
