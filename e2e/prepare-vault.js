// Legt vor dem Start des Stacks eine frische Kopie des Demo-Vaults an, in die die Tests schreiben dürfen
const { cpSync, rmSync } = require('node:fs');

rmSync('.vault', { recursive: true, force: true });
cpSync('../demo-vault', '.vault', { recursive: true });