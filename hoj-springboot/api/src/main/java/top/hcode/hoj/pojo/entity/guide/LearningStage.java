package top.hcode.hoj.pojo.entity.guide;

import com.baomidou.mybatisplus.annotation.FieldFill;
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
@TableName("learning_stage")
@ApiModel(value = "LearningStage对象", description = "OJ学习引导阶段")
public class LearningStage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "阶段编号，例如 Stage 1")
    private String code;

    @ApiModelProperty(value = "阶段标题")
    private String title;

    @ApiModelProperty(value = "阶段简介")
    private String subtitle;

    @ApiModelProperty(value = "目标方向: starter/algo/contest")
    private String targetLevel;

    @ApiModelProperty(value = "排序，升序")
    private Integer sortOrder;

    @ApiModelProperty(value = "是否启用")
    private Boolean status;

    @TableField(fill = FieldFill.INSERT)
    private Date gmtCreate;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date gmtModified;
}
