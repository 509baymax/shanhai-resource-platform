SET NAMES utf8mb4;
CREATE TABLE `user` (
 id INT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(20) NOT NULL UNIQUE,
 realname VARCHAR(20) NOT NULL,
 password VARCHAR(100) NOT NULL,
 role INT NOT NULL CHECK(role IN (1,2,3)),
 status INT NOT NULL DEFAULT 1 CHECK(status IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO `user` (id,username,realname,role,password) VALUES
(1,'admin','平台管理员',1,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(2,'supply01','天山果园合作社',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(3,'supply02','陇原农产中心',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(4,'supply03','川西文旅社',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(5,'supply04','河西职业学院',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(6,'supply05','黔山健康中心',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(7,'supply06','云岭技术社',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(8,'supply07','宁夏人才中心',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(9,'supply08','秦岭农创园',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(10,'supply09','青海高原研学社',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(11,'supply10','巴蜀智造中心',2,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(12,'demand01','江南生鲜采购站',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(13,'demand02','沪上商贸中心',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(14,'demand03','海滨旅行社',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(15,'demand04','苏州开放课堂',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(16,'demand05','杭州健康协作站',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(17,'demand06','深圳科创园',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(18,'demand07','山东人才服务社',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(19,'demand08','闽南供应链中心',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(20,'demand09','浙东研学基地',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza'),
(21,'demand10','津门装备厂',3,'$2b$10$.l7NBijEDbVcc4cq6hOQMuiIkgA0hY28Bt0p3AKva1IlopPTFEsza');
