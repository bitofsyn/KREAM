-- Hibernate(ddl-auto) 가 엔티티에서 생성하는 것과 동일한 구조.
-- PK 외 인덱스 없음: Oracle 은 FK 컬럼에 인덱스를 자동 생성하지 않는다.
create table product (
  id number(19,0) not null primary key,
  regdate timestamp,
  brand varchar2(255 char), category varchar2(255 char), collection varchar2(255 char),
  color varchar2(255 char), gender varchar2(255 char), kor_name varchar2(255 char),
  model_number varchar2(255 char), name varchar2(255 char), post_status varchar2(255 char),
  release varchar2(255 char), release_price number(19,0), sub_category varchar2(255 char)
);
create table transaction (
  id number(19,0) not null primary key, regdate timestamp,
  price number(19,0), size_type varchar2(255 char),
  product_id number(19,0) references product
);
create table sales (
  id number(19,0) not null primary key, regdate timestamp,
  period number(19,0), price number(19,0), size_type varchar2(255 char),
  status1 varchar2(255 char), status2 varchar2(255 char), status3 varchar2(255 char),
  account_id number(19,0), address_id number(19,0), customer_id number(19,0),
  product_id number(19,0) references product, purchase_id number(19,0)
);
create table purchase (
  id number(19,0) not null primary key, regdate timestamp,
  period number(19,0), price number(19,0), size_type varchar2(255 char),
  status1 varchar2(255 char), status2 varchar2(255 char), status3 varchar2(255 char),
  address_id number(19,0), card_info_id number(19,0), customer_id number(19,0),
  product_id number(19,0) references product, sales_id number(19,0)
);
create table pro_img (
  id number(19,0) not null primary key,
  file_path varchar2(255 char), file_size number(19,0), orig_file_name varchar2(255 char),
  product_id number(19,0) references product
);
create table pro_size (
  id number(19,0) not null primary key, size_type varchar2(255 char),
  product_id number(19,0) references product
);
