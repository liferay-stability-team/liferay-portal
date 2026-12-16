<#-- Common -->

<#if repeatable>
	<#assign name = "cur_" + stringUtil.replace(name, ".", "_") />
</#if>

<#assign variableName = name + ".getData()" />

<#-- Util -->

<#function getLabelCode label>
		<#return htmlUtil.escape(label)?replace("[", "&#91;")?replace("\\", "&#92;")?replace("{", "&#123;")>
</#function>

<#function getVariableReferenceCode variableName>
		<#return "${" + variableName + "}">
</#function>