/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.subscription.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Ticket;
import com.liferay.portal.kernel.model.TicketConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.service.TicketLocalService;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.subscription.model.Subscription;
import com.liferay.subscription.service.SubscriptionLocalService;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Luis Ortiz
 */
@RunWith(Arquillian.class)
public class UnsubscribeMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
		_user = UserTestUtil.addUser();
	}

	@Test
	public void testProcessAction() throws Exception {
		_testProcessAction();
		_testProcessActionWithDeletedSubscription();
	}

	private Subscription _addSubscription() throws Exception {
		return _subscriptionLocalService.addSubscription(
			_user.getUserId(), _group.getGroupId(),
			"com.liferay.blogs.model.BlogsEntry", _group.getGroupId());
	}

	private Ticket _addTicket(Subscription subscription) throws Exception {
		Ticket ticket = _ticketLocalService.addTicket(
			_group.getCompanyId(), Subscription.class.getName(),
			subscription.getSubscriptionId(), TicketConstants.TYPE_SUBSCRIPTION,
			null, null, null, ServiceContextTestUtil.getServiceContext());

		_tickets.add(ticket);

		return ticket;
	}

	private MockLiferayPortletActionRequest _processAction(Ticket ticket)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter("key", ticket.getKey());
		mockLiferayPortletActionRequest.addParameter(
			"userId", String.valueOf(_user.getUserId()));

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		return mockLiferayPortletActionRequest;
	}

	private void _testProcessAction() throws Exception {
		Subscription subscription = _addSubscription();

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(_addTicket(subscription));

		String descriptiveName = _group.getDescriptiveName(
			mockLiferayPortletActionRequest.getLocale());

		Assert.assertEquals(
			"Blog at " + descriptiveName,
			SessionMessages.get(
				mockLiferayPortletActionRequest, "subscriptionTitle"));

		Assert.assertTrue(
			SessionMessages.contains(
				mockLiferayPortletActionRequest, "unsubscribed"));
		Assert.assertEquals(
			_user.getEmailAddress(),
			SessionMessages.get(
				mockLiferayPortletActionRequest, "unsubscribedEmailAddress"));

		Assert.assertNull(
			_subscriptionLocalService.fetchSubscription(
				subscription.getSubscriptionId()));
	}

	private void _testProcessActionWithDeletedSubscription() throws Exception {
		Subscription subscription = _addSubscription();

		Ticket ticket = _addTicket(subscription);

		_subscriptionLocalService.deleteSubscription(subscription);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.subscription.web.internal.portlet.action." +
					"UnsubscribeMVCActionCommand",
				LoggerTestUtil.ERROR)) {

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_processAction(ticket);

			Assert.assertFalse(
				SessionMessages.contains(
					mockLiferayPortletActionRequest, "subscriptionTitle"));
			Assert.assertTrue(
				SessionMessages.contains(
					mockLiferayPortletActionRequest, "unsubscribed"));
			Assert.assertFalse(
				SessionMessages.contains(
					mockLiferayPortletActionRequest,
					"unsubscribedEmailAddress"));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject(filter = "mvc.command.name=/subscription/unsubscribe")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private SubscriptionLocalService _subscriptionLocalService;

	@Inject
	private TicketLocalService _ticketLocalService;

	@DeleteAfterTestRun
	private final List<Ticket> _tickets = new ArrayList<>();

	@DeleteAfterTestRun
	private User _user;

}