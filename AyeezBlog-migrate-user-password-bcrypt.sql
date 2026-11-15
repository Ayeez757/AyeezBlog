-- 禁用仍使用旧版默认口令的管理员，轮换密码后再启用。
UPDATE `user`
SET status = 0
WHERE username = 'admin'
  AND role = 1
  AND (BINARY password = 'admin'
       OR BINARY password = '$2a$10$eBH3YL6wptUNHJidoKGlzeVue1QUxgDEpHOfr0zefa6eM1IxuNfga');
