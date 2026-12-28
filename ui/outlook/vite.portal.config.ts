/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The weather view as a package for the portal's repository, which wraps it in a UI module of its own.
 * vue and @emfts/core are the portal's; everything else is inside.
 */
import { copyFileSync } from 'node:fs'
import { resolve } from 'node:path'
import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

const here = import.meta.dirname
const out = resolve(here, 'dist-portal')

export default defineConfig({
  plugins: [
    vue(),
    {
      name: 'package-files',
      closeBundle() {
        for (const f of ['package.json', 'index.d.ts', 'README.md']) copyFileSync(resolve(here, 'portal', f), resolve(out, f))
      },
    },
  ],
  publicDir: false,
  build: {
    outDir: out,
    emptyOutDir: true,
    minify: false,
    lib: { entry: resolve(here, 'src/portal/index.ts'), formats: ['es'], fileName: 'index', cssFileName: 'style' },
    rollupOptions: { external: ['vue', '@emfts/core'] },
  },
})
