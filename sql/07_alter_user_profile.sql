USE rxt_db;

-- 个人主页需要展示的公开信息
-- avatar 暂不做（前端用姓名首字生成圆牌头像，避免再引入文件存储）
ALTER TABLE `user`
  ADD COLUMN `intro`    VARCHAR(120) DEFAULT NULL COMMENT '一句话简介，个人主页展示' AFTER `name`,
  ADD COLUMN `location` VARCHAR(50)  DEFAULT NULL COMMENT '所在地区，个人主页展示'   AFTER `intro`;

-- 给演示账号补上简介，避免主页打开是一片空白
UPDATE `user` SET location = '浙江杭州', intro = '临平区种粮 12 年，主做稻花香大米与应季蔬菜，支持产地直发。'
WHERE id = 'U0000000000000001';
UPDATE `user` SET location = '浙江杭州', intro = '临平山货铺，笋干、莲藕、土鸡蛋常年有货，可少量起批。'
WHERE id = 'U0000000000000101';
UPDATE `user` SET location = '浙江湖州', intro = '家里鱼塘 40 亩，草鱼、鲫鱼现捞现发，活鱼运输有经验。'
WHERE id = 'U0000000000000102';
UPDATE `user` SET location = '上海', intro = '华东区域农产品采购，年均采购额 800 万，优先看产地直供。'
WHERE id = 'U0000000000000201';
UPDATE `user` SET location = '浙江杭州', intro = '做社区团购供应链，关注生鲜品类的稳定供货能力。'
WHERE id = 'U0000000000000202';
UPDATE `user` SET location = '浙江杭州', intro = '专注涉农信贷 8 年，服务种植养殖户与合作社。'
WHERE id = 'U261113131500001';
UPDATE `user` SET location = '浙江杭州', intro = '省农科院植保方向，擅长病虫害防治与土壤改良。'
WHERE id = 'U0000000000000003';
UPDATE `user` SET location = '平台', intro = '平台运营管理账号，主页不对外开放。'
WHERE id = 'U0000000000000004';

SELECT id, name, role, location, intro FROM `user` ORDER BY role, id;
