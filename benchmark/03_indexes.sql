-- 개선안: 상관 서브쿼리가 조회하는 FK(product_id) 컬럼에 복합 인덱스 추가.
-- 뒤쪽 컬럼은 서브쿼리가 읽는 값(min/max/정렬 대상)이라 테이블을 읽지 않고 인덱스만으로 답한다.
create index ix_transaction_product on transaction (product_id, regdate, price);
create index ix_sales_product       on sales       (product_id, price);
create index ix_purchase_product    on purchase    (product_id, price);
create index ix_pro_img_product     on pro_img     (product_id, id);
create index ix_pro_size_product    on pro_size    (product_id, size_type);
-- 키워드 검색: 앞뒤 % LIKE 는 B-tree 탐색이 불가능하므로, 테이블 대신 더 작은 인덱스를 훑게 한다.
create index ix_product_search on product
  (post_status, lower(brand||collection||category||name||kor_name||model_number));
