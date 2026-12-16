package com.project.kream.Model.Entity;

import lombok.*;

import javax.persistence.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
// 상품별 상관 서브쿼리(거래 수·최저가·최고가 등)가 전체 스캔 대신 인덱스를 타도록 한다. 근거: benchmark/RESULTS.md
@Table(indexes = @Index(name = "ix_pro_img_product", columnList = "product_id, id"))
@Builder
@SequenceGenerator(
        name="seq_proimg",
        sequenceName = "seq_proimg",
        initialValue = 1,
        allocationSize = 1
)
public class ProImg {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "seq_proimg")
    private Long id;
    private String origFileName;
    private String filePath;
    private Long fileSize;

    @ManyToOne(fetch = FetchType.LAZY)
    private Product product;


}
