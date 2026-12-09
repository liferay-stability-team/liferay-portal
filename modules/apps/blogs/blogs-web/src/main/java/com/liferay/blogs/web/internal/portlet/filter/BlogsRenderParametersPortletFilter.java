/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.portlet.filter;

import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.portal.kernel.portlet.PortletQName;
import com.liferay.portal.kernel.servlet.DynamicServletRequest;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portlet.PublicRenderParametersPool;

import jakarta.portlet.PortletException;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;
import jakarta.portlet.filter.FilterChain;
import jakarta.portlet.filter.FilterConfig;
import jakarta.portlet.filter.PortletFilter;
import jakarta.portlet.filter.RenderFilter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.IOException;

import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Aswin Narayanadas
 */
@Component(
	property = "jakarta.portlet.name=" + BlogsPortletKeys.BLOGS,
	service = PortletFilter.class
)
public class BlogsRenderParametersPortletFilter implements RenderFilter {

	@Override
	public void destroy() {
	}

	@Override
	public void doFilter(
			RenderRequest renderRequest, RenderResponse renderResponse,
			FilterChain filterChain)
		throws IOException, PortletException {

		HttpServletRequest httpServletRequest = _portal.getHttpServletRequest(
			renderRequest);

		String portletNamespace = _portal.getPortletNamespace(
			_portal.getPortletId(renderRequest));

		boolean categoryIdParam = _hasURLParam(
			httpServletRequest, _CATEGORY_ID, portletNamespace);
		boolean tagParam = _hasURLParam(
			httpServletRequest, _TAG, portletNamespace);

		if (categoryIdParam != tagParam) {
			String resetParameterName = categoryIdParam ? _TAG : _CATEGORY_ID;

			DynamicServletRequest dynamicServletRequest =
				_unwrapDynamicServletRequest(httpServletRequest);

			if (dynamicServletRequest != null) {
				String resetValue = categoryIdParam ? "" : "0";

				dynamicServletRequest.setParameter(
					resetParameterName, resetValue);
			}

			ThemeDisplay themeDisplay =
				(ThemeDisplay)renderRequest.getAttribute(WebKeys.THEME_DISPLAY);

			Map<String, String[]> publicRenderParameters =
				PublicRenderParametersPool.get(
					httpServletRequest, themeDisplay.getPlid());

			Set<Map.Entry<String, String[]>> entrySet =
				publicRenderParameters.entrySet();

			entrySet.removeIf(
				entry -> {
					String key = entry.getKey();

					return key.equals(
						PortletQName.PUBLIC_RENDER_PARAMETER_NAMESPACE +
							resetParameterName);
				});
		}

		filterChain.doFilter(renderRequest, renderResponse);
	}

	@Override
	public void init(FilterConfig filterConfig) {
	}

	private boolean _hasQueryStringParam(
		String parameterName, String queryString) {

		String parameterPrefix = parameterName + "=";

		if (queryString.startsWith(parameterPrefix)) {
			return true;
		}

		return queryString.contains("&" + parameterPrefix);
	}

	private boolean _hasURLParam(
		HttpServletRequest httpServletRequest, String name,
		String portletNamespace) {

		String queryString = httpServletRequest.getQueryString();

		if (queryString == null) {
			return false;
		}

		if (_hasQueryStringParam(
				PortletQName.PUBLIC_RENDER_PARAMETER_NAMESPACE + name,
				queryString) ||
			_hasQueryStringParam(portletNamespace + name, queryString)) {

			return true;
		}

		return false;
	}

	private DynamicServletRequest _unwrapDynamicServletRequest(
		HttpServletRequest httpServletRequest) {

		while (httpServletRequest instanceof HttpServletRequestWrapper) {
			if (httpServletRequest instanceof DynamicServletRequest) {
				return (DynamicServletRequest)httpServletRequest;
			}

			HttpServletRequestWrapper httpServletRequestWrapper =
				(HttpServletRequestWrapper)httpServletRequest;

			httpServletRequest =
				(HttpServletRequest)httpServletRequestWrapper.getRequest();
		}

		return null;
	}

	private static final String _CATEGORY_ID = "categoryId";

	private static final String _TAG = "tag";

	@Reference
	private Portal _portal;

}