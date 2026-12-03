import assert from 'node:assert/strict';
import test from 'node:test';
import { mapCommentPathToPagePath, twikooKeysForUrl } from '../src/utils/twikoo.js';

test('友链页保留历史相对路径和完整 URL 对应的评论', () => {
  globalThis.window = { location: { origin: 'https://example.test' } };
  try {
    assert.equal(mapCommentPathToPagePath('/link'), '/links');
    assert.deepEqual(twikooKeysForUrl('/link'), [
      '/link', 'https://example.test/link', '/links', 'https://example.test/links',
    ]);
  } finally {
    delete globalThis.window;
  }
});
