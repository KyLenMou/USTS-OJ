package top.hcode.hoj.pojo.entity.guide;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("learning_node")
@ApiModel(value = "LearningNode对象", description = "OJ学习引导知识节点")
public class LearningNode implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "所属阶段ID")
    private Long stageId;

    @ApiModelProperty(value = "节点标题")
    private String title;

    @ApiModelProperty(value = "卡片一句话简介")
    private String brief;

    @ApiModelProperty(value = "难度展示文本")
    private String difficulty;

    @ApiModelProperty(value = "建议学习耗时")
    private String estHours;

    @ApiModelProperty(value = "绑定的公开训练题单ID")
    @TableField(updateStrategy = FieldStrategy.IGNORED)
    private Long trainingId;

    @ApiModelProperty(value = "逗号分隔的题目展示ID列表")
    private String problemIds;

    @ApiModelProperty(value = "逗号分隔的算法标签ID列表")
    private String tagIds;

    @ApiModelProperty(value = "逗号分隔的前置节点ID列表")
    private String prerequisiteIds;

    @ApiModelProperty(value = "学习要点，按行分隔")
    private String objectives;

    @ApiModelProperty(value = "C++参考模板")
    private String templateCpp;

    @ApiModelProperty(value = "Python参考模板")
    private String templatePython;

    @ApiModelProperty(value = "Java参考模板")
    private String templateJava;

    @ApiModelProperty(value = "配套参考资料JSON数组")
    private String docLinks;

    @ApiModelProperty(value = "节点通关百分比阈值(1-100)")
    private Integer passThreshold;

    @ApiModelProperty(value = "全站同标签AC达到该题数视为掌握(0表示关闭)")
    private Integer tagMasteryTarget;

    @ApiModelProperty(value = "排序，升序")
    private Integer sortOrder;

    @ApiModelProperty(value = "是否启用")
    private Boolean status;

    @TableField(fill = FieldFill.INSERT)
    private Date gmtCreate;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date gmtModified;
}
