<%--
/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
JournalArticle journalArticle = journalContentDisplayContext.getArticle();
%>

<c:if test="<%= journalArticle != null %>">
	<clay:vertical-card
		verticalCard="<%= new JournalArticleVerticalCard(journalArticle, journalContentDisplayContext.getAssetRenderer(), renderRequest) %>"
	/>
</c:if>