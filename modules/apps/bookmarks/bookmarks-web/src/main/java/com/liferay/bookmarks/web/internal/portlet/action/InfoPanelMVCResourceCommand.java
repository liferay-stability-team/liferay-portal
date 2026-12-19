/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bookmarks.web.internal.portlet.action;

import com.liferay.bookmarks.constants.BookmarksPortletKeys;
import com.liferay.bookmarks.constants.BookmarksWebKeys;
import com.liferay.bookmarks.model.BookmarksEntry;
import com.liferay.bookmarks.model.BookmarksFolder;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.trash.TrashHelper;
import com.liferay.trash.util.TrashWebKeys;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.Collections;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sergio González
 */
@Component(
	property = {
		"jakarta.portlet.name=" + BookmarksPortletKeys.BOOKMARKS,
		"jakarta.portlet.name=" + BookmarksPortletKeys.BOOKMARKS_ADMIN,
		"mvc.command.name=/bookmarks/info_panel"
	},
	service = MVCResourceCommand.class
)
public class InfoPanelMVCResourceCommand extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		List<BookmarksEntry> bookmarksEntries = ActionUtil.getEntries(
			resourceRequest);
		List<BookmarksFolder> bookmarksFolders = ActionUtil.getFolders(
			resourceRequest);

		if (ListUtil.isEmpty(bookmarksEntries) &&
			ListUtil.isEmpty(bookmarksFolders)) {

			bookmarksFolders = Collections.singletonList(
				ActionUtil.getFolder(resourceRequest));
		}

		resourceRequest.setAttribute(
			BookmarksWebKeys.BOOKMARKS_ENTRIES, bookmarksEntries);
		resourceRequest.setAttribute(
			BookmarksWebKeys.BOOKMARKS_FOLDERS, bookmarksFolders);
		resourceRequest.setAttribute(TrashWebKeys.TRASH_HELPER, _trashHelper);

		include(resourceRequest, resourceResponse, "/bookmarks/info_panel.jsp");
	}

	@Reference
	private TrashHelper _trashHelper;

}