import assert from 'node:assert/strict';
import test from 'node:test';
import axios from 'axios';

test('归档和评论使用后端实际页大小读取全部文章', async () => {
  const pages = [];
  axios.defaults.adapter = async ({ url }) => {
    const params = new URL(url, 'http://example.test').searchParams;
    const page = Number(params.get('page'));
    pages.push(page);
    const rows = page === 1 ? [{ id: 'a' }, { id: 'b' }] : [{ id: 'c' }];
    return { data: { code: 200, data: { rows, total: 3, pageSize: 2 } } };
  };

  const { fetchAllPosts } = await import('../src/api/index.js');
  assert.deepEqual(await fetchAllPosts(), [{ id: 'a' }, { id: 'b' }, { id: 'c' }]);
  assert.deepEqual(pages, [1, 2]);
});
