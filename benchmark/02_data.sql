-- 더미 데이터. &1 = 상품 수(P). 자식 테이블은 P 에 비례.
--   pro_img 2P, pro_size 6P, transaction 10P, sales 5P, purchase 5P
-- dbms_random 시드를 고정해 매번 같은 데이터가 만들어진다.
set verify off
exec dbms_random.seed(20261216)

insert /*+ append */ into product
select n, timestamp '2025-01-01 00:00:00' + numtodsinterval(dbms_random.value(0, 700*86400), 'SECOND'),
  b.brand,
  case when r.c < 50 then '스니커즈' when r.c < 75 then '의류' when r.c < 90 then '패션잡화' when r.c < 96 then '테크' else '라이프' end,
  'Collection ' || mod(n * 7, 40),
  decode(mod(n, 5), 0, 'BLACK', 1, 'WHITE', 2, 'RED', 3, 'BLUE', 'GREY'),
  decode(mod(n, 3), 0, 'MEN', 1, 'WOMEN', 'KIDS'),
  b.kor || ' ' || decode(mod(n, 4), 0, '덩크 로우', 1, '에어포스', 2, '후디', '조거 팬츠') || ' ' || n,
  dbms_random.string('U', 2) || trunc(dbms_random.value(1000, 9999)) || '-' || lpad(mod(n, 1000), 3, '0'),
  b.brand || ' ' || decode(mod(n, 4), 0, 'Dunk Low', 1, 'Air Force', 2, 'Hoodie', 'Jogger Pants') || ' ' || n,
  case when r.s < 80 then '게시중' when r.s < 90 then '게시대기' when r.s < 95 then '게시종료' else '게시중지' end,
  to_char(date '2020-01-01' + mod(n, 2000), 'YY/MM/DD'),
  (trunc(dbms_random.value(5, 60))) * 10000,
  case when r.c < 50 then null when r.c < 60 then '아우터' when r.c < 68 then '상의' when r.c < 75 then '하의' when r.c < 90 then '가방' else '기타' end
from (select level n from dual connect by level <= &1)
  cross apply (select mod(n * 13, 100) c, mod(n * 37, 100) s from dual) r
  cross apply (select decode(mod(n, 20), 0,'Nike',1,'Jordan',2,'Adidas',3,'New Balance',4,'Converse',5,'Vans',6,'Asics',7,'Supreme',8,'Stussy',9,'IAB Studio',
                 10,'Apple',11,'Sony',12,'Lego',13,'Palace',14,'Carhartt',15,'The North Face',16,'Arcteryx',17,'Salomon',18,'Puma','Reebok') brand,
               decode(mod(n, 20), 0,'나이키',1,'조던',2,'아디다스',3,'뉴발란스',4,'컨버스',5,'반스',6,'아식스',7,'슈프림',8,'스투시',9,'아이앱 스튜디오',
                 10,'애플',11,'소니',12,'레고',13,'팔라스',14,'칼하트',15,'노스페이스',16,'아크테릭스',17,'살로몬',18,'푸마','리복') kor from dual) b;
commit;

insert /*+ append */ into pro_img
select level, '/lib/product/', 1000 + mod(level, 5000), 'img_' || level || '.png', ceil(level / 2)
from dual connect by level <= 2 * &1;
commit;

insert /*+ append */ into pro_size
select level, to_char(230 + 10 * mod(level, 6)), ceil(level / 6)
from dual connect by level <= 6 * &1;
commit;

-- 거래/입찰은 인기 상품에 몰리도록 편중(제곱 분포)
insert /*+ append */ into transaction
select rownum, timestamp '2025-01-01 00:00:00' + numtodsinterval(dbms_random.value(0, 700*86400), 'SECOND'),
  trunc(dbms_random.value(5, 150)) * 10000, to_char(230 + 10 * trunc(dbms_random.value(0, 6))),
  greatest(1, ceil(power(dbms_random.value, 2) * &1))
from (select level from dual connect by level <= 1000) a, (select level from dual connect by level <= &1 / 100) b;
commit;

insert /*+ append */ into sales
select rownum, timestamp '2025-01-01 00:00:00' + numtodsinterval(dbms_random.value(0, 700*86400), 'SECOND'),
  30, trunc(dbms_random.value(5, 150)) * 10000, to_char(230 + 10 * trunc(dbms_random.value(0, 6))),
  '판매입찰', '입찰중', null, null, null, trunc(dbms_random.value(1, 50000)),
  greatest(1, ceil(power(dbms_random.value, 2) * &1)), null
from (select level from dual connect by level <= 500) a, (select level from dual connect by level <= &1 / 100) b;
commit;

insert /*+ append */ into purchase
select rownum, timestamp '2025-01-01 00:00:00' + numtodsinterval(dbms_random.value(0, 700*86400), 'SECOND'),
  30, trunc(dbms_random.value(5, 150)) * 10000, to_char(230 + 10 * trunc(dbms_random.value(0, 6))),
  '구매입찰', '입찰중', null, null, null, trunc(dbms_random.value(1, 50000)),
  greatest(1, ceil(power(dbms_random.value, 2) * &1)), null
from (select level from dual connect by level <= 500) a, (select level from dual connect by level <= &1 / 100) b;
commit;

exec dbms_stats.gather_schema_stats(user)
select table_name, num_rows, blocks from user_tables order by 1;
