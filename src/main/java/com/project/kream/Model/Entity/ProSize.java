package com.project.kream.Model.Entity;

import lombok.*;

import javax.persistence.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
// 상품별 상관 서브쿼리(거래 수·최저가·최고가 등)가 전체 스캔 대신 인덱스를 타도록 한다. 근거: benchmark/RESULTS.md
@Table(indexes = @Index(name = "ix_pro_size_product", columnList = "product_id, size_type"))
@Builder
@SequenceGenerator(
        name="seq_size",
        sequenceName = "seq_size",
        initialValue = 1,
        allocationSize = 1
)
public class ProSize {
    @Id
    @GeneratedValue
    private Long id;
    private String sizeType;

    @ManyToOne(fetch = FetchType.LAZY)
    private Product product;

    public void update(String sizeType) {
        this.sizeType = sizeType;
    }
}
