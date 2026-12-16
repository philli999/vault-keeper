import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { GraphPage } from './graph-page';

describe('GraphPage', () => {
  let fixture: ComponentFixture<GraphPage>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [GraphPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    fixture = TestBed.createComponent(GraphPage);
  });

  it('should create', () => {
    expect(fixture.componentInstance).toBeTruthy();
  });
});
