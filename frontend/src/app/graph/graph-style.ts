import { StylesheetJson } from "cytoscape";

function resolve(token: string): string {
  const probe = document.createElement('span');
  probe.style.color = `var(${token})`;
  document.body.appendChild(probe);
  const color = getComputedStyle(probe).color;
  probe.remove();
  return color;
}

export function graphStyle(): StylesheetJson {
  const c = {
    primary: resolve('--mat-sys-primary'),
    secondary: resolve('--mat-sys-secondary'),
    tertiary: resolve('--mat-sys-tertiary'),
    error: resolve('--mat-sys-error'),
    outline: resolve('--mat-sys-outline'),
    outlineVariant: resolve('--mat-sys-outline-variant'),
    text: resolve('--mat-sys-on-surface'),
  };
  return [
    { selector: 'node', style: {
        'background-color': c.outline,
        label: 'data(label)',
        color: c.text,
        'font-size': 10,
        'text-valign': 'bottom',
        'text-margin-y': 4,
        width: 'mapData(degree, 0, 12, 14, 44)',
        height: 'mapData(degree, 0, 12, 14, 44)',
    } },
    { selector: 'node.npc', style: { 'background-color': c.primary } },
    { selector: 'node.location', style: { 'background-color': c.tertiary } },
    { selector: 'node.faction', style: { 'background-color': c.secondary } },
    { selector: 'node.monster', style: { 'background-color': c.error } },
    { selector: 'node:selected', style: { 'border-width': 3, 'border-color': c.text } },
    { selector: 'edge', style: {
        width: 1,
        'line-color': c.outlineVariant,
        'curve-style': 'bezier',
        'target-arrow-shape': 'triangle',
        'target-arrow-color': c.outlineVariant,
        'arrow-scale': 0.6,
    } },
    { selector: '.faded', style: { opacity: 0.15 } },
    { selector: '.hidden', style: { display: 'none' } },
  ];
}
