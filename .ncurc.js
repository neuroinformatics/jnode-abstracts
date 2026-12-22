// Keep @types/node on the 26.x line to match the Node.js version used for
// the build and deployment, as its "latest" dist-tag moves on to newer major
// lines.
// Keep sass-embedded on the 1.x line, as the peer dependency of Vite does not
// allow 2.x yet and npm fails to resolve the dependencies with it.
const MINOR_ONLY = ['@types/node', 'sass-embedded'];

export default {
  target: (name) => (MINOR_ONLY.includes(name) ? 'minor' : 'latest'),
};
