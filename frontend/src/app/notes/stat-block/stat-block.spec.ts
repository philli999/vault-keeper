import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatBlock } from './stat-block';

describe('StatBlock', () => {
  let fixture: ComponentFixture<StatBlock>;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [StatBlock] });
    fixture = TestBed.createComponent(StatBlock);
  });

  async function render(frontmatter: Record<string, unknown>) {
    fixture.componentRef.setInput('frontmatter', frontmatter);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('zeigt RK, TP und HG in fester Reihenfolge', async () => {
    const el = await render({ cr: '1/4', hp: 7, ac: 15 });

    const labels = [...el.querySelectorAll('.label')].map(e => e.textContent);
    const values = [...el.querySelectorAll('.value')].map(e => e.textContent);
    expect(labels).toEqual(['RK', 'TP', 'HG']);
    expect(values).toEqual(['15', '7', '1/4']);
  });

  it('zeigt nur vorhandene Werte', async () => {
    const el = await render({ hp: 24 });

    expect(el.querySelectorAll('.stat').length).toBe(1);
    expect(el.textContent).toContain('TP');
  });

  it('zeigt nichts ohne Kampfwerte', async () => {
    const el = await render({ species: 'Mensch' });

    expect(el.querySelector('.stat-block')).toBeNull();
  });
});
