"""기존 코드가 실행하는 SQL(BEFORE) 과 개선안 SQL(AFTER).

BEFORE 는 저장소의 JPQL/QueryDSL 을 Hibernate 가 Oracle 용으로 번역한 것과 같은 형태로 옮겼다.
  - 키워드 검색 : ProductRepository.findAllByBrandOrCollectionOrCategoryOrNameOrKorNameOrModelNumber (+ count)
  - 필터 검색   : ProductRepositoryImpl.ProductSearch (orderFlag=popular, 가격 필터 없음)
  - N+1        : ProductService.userList 가 결과 행마다 호출하는 SalesRepository.findByProductId
  - 인기 상품   : ProductRepositoryImpl.Popular
"""

CONCAT = "lower(p.brand||p.collection||p.category||p.name||p.kor_name||p.model_number)"
PCOLS = ("p.id, p.regdate, p.brand, p.category, p.collection, p.color, p.gender, p.kor_name, "
         "p.model_number, p.name, p.post_status, p.release, p.release_price, p.sub_category")

KW_PAGE = f"""select {PCOLS} from product p
where p.post_status = :st and {CONCAT} like :kw
order by p.id desc fetch first :n rows only"""

KW_COUNT = f"""select count(p.id) from product p
where p.post_status = :st and {CONCAT} like :kw"""

SEARCH_SELECT = """select p.id, p.brand, p.collection, p.category, p.sub_category, p.kor_name, p.name, p.gender,
  p.release, p.release_price, p.model_number, p.color, p.post_status, p.regdate,
  (select count(t.id) from transaction t where t.product_id = p.id) as amount,
  (select min(s.price) from sales s where s.product_id = p.id) as mini,
  (select max(pu.price) from purchase pu where pu.product_id = p.id) as maxx,
  (select (t.price - p.release_price) / p.release_price * 100 from transaction t
    where t.regdate = (select max(t2.regdate) from transaction t2 where t2.product_id = p.id)
      and t.product_id = p.id) as premium,
  (select i.orig_file_name from pro_img i
    where i.id = (select min(i2.id) from pro_img i2 where i2.product_id = p.id)) as origFileName
from product p
where {filters}p.brand is not null and p.collection is not null
  and p.id in (select distinct ps.product_id from pro_size ps)
  and p.post_status = :st
order by amount desc"""

SEARCH_ALL = SEARCH_SELECT.format(filters="")
SEARCH_FILTERED = SEARCH_SELECT.format(filters="p.category = :cat and p.brand = :brand and ")

N1_MIN = "select min(s.price) from sales s where s.product_id = :id"

POPULAR = """select p.id,
  (select i.orig_file_name from pro_img i
    where i.id = (select min(i2.id) from pro_img i2 where i2.product_id = p.id)) as origFileName,
  p.brand, p.name,
  (select min(s.price) from sales s where s.product_id = p.id) as mini,
  (select count(t.id) from transaction t where p.id = t.product_id) as amount
from product p
where p.post_status = :st
order by amount desc fetch first 12 rows only"""
