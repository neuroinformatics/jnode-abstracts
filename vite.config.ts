import { readFile } from 'node:fs/promises';
import react from '@vitejs/plugin-react';
import { Ajv } from 'ajv';
import standaloneCode from 'ajv/dist/standalone/index.js';
import addFormats from 'ajv-formats';
import { defineConfig, type Plugin } from 'vite';

// vendor chunks by how widely they are used; a group also captures the dependencies of its packages unless a group
// with a higher priority captured them first, so React has the highest priority and everything else falls back to
// vendor-misc
const VENDOR_GROUPS: { name: string; packages: string[] }[] = [
  // the user interface used on every page
  {
    name: 'vendor-ui',
    packages: [
      'react-router',
      'react-router-dom',
      'react-router-bootstrap',
      '@reduxjs/toolkit',
      'redux',
      'react-redux',
      'react-bootstrap',
      '@fortawesome/fontawesome-svg-core',
      '@fortawesome/free-solid-svg-icons',
      '@fortawesome/react-fontawesome',
    ],
  },
  // large libraries of single pages
  { name: 'vendor-scheduler', packages: ['dhtmlx-scheduler'] },
  { name: 'vendor-leaflet', packages: ['leaflet', 'react-leaflet'] },
];

// matches modules of the given packages, with either path separator
const packagesPattern = (packages: string[]): RegExp =>
  new RegExp(`node_modules[\\\\/](${packages.map((p) => p.replace('/', '[\\\\/]')).join('|')})[\\\\/]`);

// the styles of dhtmlx-scheduler load the Inter font from Google; ConferenceSchedular.tsx imports it from this site instead
const removeRemoteFonts = (): Plugin => ({
  name: 'remove-remote-fonts',
  enforce: 'pre',
  transform(code, id) {
    if (!/dhtmlx-scheduler.*\.css/.test(id)) {
      return null;
    }
    return { code: code.replace(/@font-face\s*{[^}]*fonts\.gstatic\.com[^}]*}/g, ''), map: null };
  },
});

// `import validate from './Schema.json?validator'` gives the validation function of a JSON schema; it is generated here,
// as compiling the schema in the browser would need eval, which the content security policy does not allow
const jsonSchemaValidators = (): Plugin => {
  const query = '?validator';
  const prefix = '\0json-schema-validator:';
  return {
    name: 'json-schema-validators',
    enforce: 'pre',
    async resolveId(source, importer) {
      if (!source.endsWith(`.json${query}`)) {
        return null;
      }
      const resolved = await this.resolve(source.slice(0, -query.length), importer);
      // vite does not resolve the imports of modules named .json
      return resolved && `${prefix}${resolved.id}.js`;
    },
    async load(id) {
      if (!id.startsWith(prefix)) {
        return null;
      }
      const file = id.slice(prefix.length, -'.js'.length);
      this.addWatchFile(file);
      const ajv = new Ajv({ code: { source: true, esm: true } });
      addFormats.default(ajv);
      const validate = ajv.compile(JSON.parse(await readFile(file, 'utf8')));
      // ajv refers to its helpers and formats with require, also in ES modules
      const imports: string[] = [];
      const code = standaloneCode.default(ajv, validate).replace(/\brequire\(("[^"]+")\)/g, (_, name: string) => {
        imports.push(`import * as required${imports.length} from ${name};`);
        return `required${imports.length - 1}`;
      });
      return { code: `${imports.join('\n')}\n${code}`, map: null, moduleType: 'js' };
    },
  };
};

// https://vite.dev/config/
export default defineConfig({
  root: 'frontend',
  build: {
    outDir: '../src/main/resources/static',
    emptyOutDir: true,
    // in kB; dhtmlx-scheduler alone is about 540 kB and cannot be split further
    chunkSizeWarningLimit: 600,
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: 'vendor-react', test: packagesPattern(['react', 'react-dom', 'scheduler']), priority: 3 },
            ...VENDOR_GROUPS.map(({ name, packages }) => ({ name, test: packagesPattern(packages), priority: 2 })),
            { name: 'vendor-misc', test: /node_modules[\\/]/, priority: 1 },
          ],
        },
      },
    },
  },
  plugins: [react(), removeRemoteFonts(), jsonSchemaValidators()],
  server: {
    proxy: {
      '^/api/': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
