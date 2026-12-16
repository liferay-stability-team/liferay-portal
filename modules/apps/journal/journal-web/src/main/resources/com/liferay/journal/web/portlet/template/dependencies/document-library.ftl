<#include "init.ftl">

<#assign
	localeVariable = "locale"

	labelName = "languageUtil.format(" + localeVariable + ", \"download-x\", \"" + getLabelCode(label) + "\", false)"
/>

<a href="${getVariableReferenceCode(variableName)}">
	${getVariableReferenceCode(labelName)}
</a>