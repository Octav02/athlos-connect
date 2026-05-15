
'use client'

import { useAuth } from '@/context/AuthContext'
import { useEffect, useState } from 'react'
import { useRouter, usePathname } from 'next/navigation'
import Link from 'next/link'
import { eventsApi, EventDto, friendsApi, chatApi } from '@/lib/api'
import { createLogger } from '@/lib/logger'
import { ChatRoomDto } from '@/types/chat'
import ChatNotifications from '@/components/chat/ChatNotifications'

const logger = createLogger('Dashboard')

export default function Dashboard() {
    const { user, isLoading, logout } = useAuth()
    const router = useRouter()
    const pathname = usePathname()

    const [upcomingEvents, setUpcomingEvents] = useState<EventDto[]>([])
    const [createdEvents, setCreatedEvents] = useState<EventDto[]>([])
    const [friendsCount, setFriendsCount] = useState(0)
    const [pendingRequestsCount, setPendingRequestsCount] = useState(0)
    const [recentChats, setRecentChats] = useState<ChatRoomDto[]>([])
    const [dataLoading, setDataLoading] = useState(true)

    useEffect(() => {
        if (!isLoading && !user) {
            router.push('/')
        }
    }, [isLoading, user, router])

    useEffect(() => {
        const fetchDashboardData = async () => {
            if (!user) return

            try {
                setDataLoading(true)
                logger.info('Fetching dashboard data')

                const upcomingEventsResponse = await eventsApi.getUserUpcomingEvents()
                const participations = upcomingEventsResponse.data.content || []

                const eventPromises = participations.map(async (participation) => {
                    try {
                        const eventResponse = await eventsApi.getEvent(participation.eventId)
                        return eventResponse.data
                    } catch (error) {
                        logger.error(`Failed to fetch event ${participation.eventId}`, error)
                        return null
                    }
                })

                const eventResults = await Promise.all(eventPromises)
                setUpcomingEvents(eventResults.filter((event): event is EventDto => event !== null))

                const createdEventsResponse = await eventsApi.getCreatedEvents()
                setCreatedEvents(createdEventsResponse.data.content || [])

                const friendsResponse = await friendsApi.getFriends(user.id)
                setFriendsCount(friendsResponse.data.length)

                const pendingRequestsResponse = await friendsApi.getReceivedRequests(user.id)
                setPendingRequestsCount(pendingRequestsResponse.data.length)

                try {
                    const chatResponse = await chatApi.getChatRooms()
                    setRecentChats(chatResponse.data.chatRooms.slice(0, 3))
                } catch (error) {
                    logger.error('Failed to fetch chat rooms', error)
                }

                logger.info('Dashboard data fetched successfully')
            } catch (error) {
                logger.error('Failed to fetch dashboard data', error)
            } finally {
                setDataLoading(false)
            }
        }

        if (user) {
            fetchDashboardData()
        }
    }, [user])

    if (isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    const navLinks = [
        { name: 'Dashboard', href: '/dashboard', icon: (
                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                    <path d="M10.707 2.293a1 1 0 00-1.414 0l-7 7a1 1 0 001.414 1.414L4 10.414V17a1 1 0 001 1h2a1 1 0 001-1v-2a1 1 0 011-1h2a1 1 0 011 1v2a1 1 0 001 1h2a1 1 0 001-1v-6.586l.293.293a1 1 0 001.414-1.414l-7-7z" />
                </svg>
            ) },
        { name: 'Friends', href: '/friends', icon: (
                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                    <path d="M9 6a3 3 0 11-6 0 3 3 0 016 0zM17 6a3 3 0 11-6 0 3 3 0 016 0zM12.93 17c.046-.327.07-.66.07-1a6.97 6.97 0 00-1.5-4.33A5 5 0 0119 16v1h-6.07zM6 11a5 5 0 015 5v1H1v-1a5 5 0 015-5z" />
                </svg>
            ) },
        { name: 'Events', href: '/events', icon: (
                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                    <path fillRule="evenodd" d="M6 2a1 1 0 00-1 1v1H4a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V6a2 2 0 00-2-2h-1V3a1 1 0 10-2 0v1H7V3a1 1 0 00-1-1zm0 5a1 1 0 000 2h8a1 1 0 100-2H6z" clipRule="evenodd" />
                </svg>
            ) },
        { name: 'Chat', href: '/chat', icon: (
                <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-2" viewBox="0 0 20 20" fill="currentColor">
                    <path fillRule="evenodd" d="M18 10c0 3.866-3.582 7-8 7a8.841 8.841 0 01-4.083-.98L2 17l1.338-3.123C2.493 12.767 2 11.434 2 10c0-3.866 3.582-7 8-7s8 3.134 8 7zM7 9H5v2h2V9zm8 0h-2v2h2V9zM9 9h2v2H9V9z" clipRule="evenodd" />
                </svg>
            ) },
    ]

    return (
        <div className="min-h-screen bg-gray-50">
            <header className="bg-white shadow">
                <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 flex justify-between items-center">
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">Athlos Connect</h1>
                    <div className="flex items-center space-x-4">
                        <ChatNotifications />
                        <span className="text-sm text-gray-700">
                            Welcome, {user?.firstName}!
                        </span>
                        <button
                            onClick={logout}
                            className="rounded-md bg-red-600 px-3 py-2 text-sm font-medium text-white hover:bg-red-700"
                        >
                            Logout
                        </button>
                    </div>
                </div>
            </header>

            <nav className="bg-white border-b border-gray-200">
                <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
                    <div className="flex h-14 justify-start">
                        <div className="flex">
                            {navLinks.map((link) => (
                                <Link
                                    key={link.name}
                                    href={link.href}
                                    className={`${
                                        pathname === link.href
                                            ? 'border-blue-500 text-blue-600'
                                            : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'
                                    } inline-flex items-center px-4 pt-1 border-b-2 text-sm font-medium`}
                                >
                                    {link.icon}
                                    {link.name}
                                </Link>
                            ))}
                        </div>
                    </div>
                </div>
            </nav>

            <main>
                <div className="mx-auto max-w-7xl py-6 sm:px-6 lg:px-8">
                    <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4 mb-6">
                        <div className="bg-white overflow-hidden shadow rounded-lg">
                            <div className="px-4 py-5 sm:p-6">
                                <dl>
                                    <dt className="text-sm font-medium text-gray-500 truncate">Upcoming Events</dt>
                                    <dd className="mt-1 text-3xl font-semibold text-gray-900">
                                        {dataLoading ? (
                                            <div className="h-8 w-8 border-t-2 border-b-2 border-blue-500 rounded-full animate-spin"></div>
                                        ) : (
                                            upcomingEvents.length
                                        )}
                                    </dd>
                                </dl>
                            </div>
                            <div className="bg-gray-50 px-4 py-3 flex justify-end">
                                <Link href="/events" className="text-sm font-medium text-blue-600 hover:text-blue-500">
                                    View all events
                                </Link>
                            </div>
                        </div>

                        <Link href="/friends" className="block group">
                            <div className="bg-white overflow-hidden shadow rounded-lg transition-all duration-200 border border-transparent group-hover:border-blue-200 group-hover:shadow-md">
                                <div className="px-4 py-5 sm:p-6">
                                    <dl>
                                        <dt className="text-sm font-medium text-gray-500 truncate group-hover:text-blue-600">Friends</dt>
                                        <dd className="mt-1 text-3xl font-semibold text-gray-900 group-hover:text-blue-600">
                                            {dataLoading ? (
                                                <div className="h-8 w-8 border-t-2 border-b-2 border-blue-500 rounded-full animate-spin"></div>
                                            ) : (
                                                friendsCount
                                            )}
                                        </dd>
                                    </dl>
                                </div>
                                <div className="bg-gray-50 px-4 py-3 flex justify-end">
                                    <span className="text-sm font-medium text-blue-600">
                                        Manage friends
                                        <svg xmlns="http://www.w3.org/2000/svg" className="inline-block h-4 w-4 ml-1" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </span>
                                </div>
                            </div>
                        </Link>

                        <Link href="/friends/requests" className="block group">
                            <div className="bg-white overflow-hidden shadow rounded-lg transition-all duration-200 border border-transparent group-hover:border-blue-200 group-hover:shadow-md">
                                <div className="px-4 py-5 sm:p-6">
                                    <dl>
                                        <dt className="text-sm font-medium text-gray-500 truncate group-hover:text-blue-600">Friend Requests</dt>
                                        <dd className="mt-1 text-3xl font-semibold text-gray-900 group-hover:text-blue-600">
                                            {dataLoading ? (
                                                <div className="h-8 w-8 border-t-2 border-b-2 border-blue-500 rounded-full animate-spin"></div>
                                            ) : (
                                                pendingRequestsCount
                                            )}
                                        </dd>
                                    </dl>
                                </div>
                                <div className="bg-gray-50 px-4 py-3 flex justify-end">
                                    <span className="text-sm font-medium text-blue-600">
                                        View requests
                                        <svg xmlns="http://www.w3.org/2000/svg" className="inline-block h-4 w-4 ml-1" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </span>
                                </div>
                            </div>
                        </Link>

                        <Link href="/chat" className="block group">
                            <div className="bg-white overflow-hidden shadow rounded-lg transition-all duration-200 border border-transparent group-hover:border-blue-200 group-hover:shadow-md">
                                <div className="px-4 py-5 sm:p-6">
                                    <dl>
                                        <dt className="text-sm font-medium text-gray-500 truncate group-hover:text-blue-600">Chat Conversations</dt>
                                        <dd className="mt-1 text-3xl font-semibold text-gray-900 group-hover:text-blue-600">
                                            {dataLoading ? (
                                                <div className="h-8 w-8 border-t-2 border-b-2 border-blue-500 rounded-full animate-spin"></div>
                                            ) : (
                                                recentChats.length
                                            )}
                                        </dd>
                                    </dl>
                                </div>
                                <div className="bg-gray-50 px-4 py-3 flex justify-end">
                                    <span className="text-sm font-medium text-blue-600">
                                        Open chat
                                        <svg xmlns="http://www.w3.org/2000/svg" className="inline-block h-4 w-4 ml-1" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </span>
                                </div>
                            </div>
                        </Link>
                    </div>

                    <div className="bg-white shadow-sm rounded-lg mb-6">
                        <div className="px-4 py-4 sm:px-6">
                            <h3 className="text-lg font-medium leading-6 text-gray-900">Quick Actions</h3>
                            <div className="mt-4 grid grid-cols-2 gap-4 md:grid-cols-4">
                                <Link
                                    href="/friends/search"
                                    className="flex flex-col items-center justify-center p-4 border border-gray-200 rounded-lg hover:bg-blue-50 hover:border-blue-200"
                                >
                                    <svg xmlns="http://www.w3.org/2000/svg" className="h-8 w-8 text-blue-600 mb-2" viewBox="0 0 20 20" fill="currentColor">
                                        <path d="M8 9a3 3 0 100-6 3 3 0 000 6zM8 11a6 6 0 016 6H2a6 6 0 016-6zM16 7a1 1 0 10-2 0v1h-1a1 1 0 100 2h1v1a1 1 0 102 0v-1h1a1 1 0 100-2h-1V7z" />
                                    </svg>
                                    <span className="text-sm font-medium text-gray-900">Find Friends</span>
                                </Link>

                                <Link
                                    href="/friends/requests"
                                    className="flex flex-col items-center justify-center p-4 border border-gray-200 rounded-lg hover:bg-blue-50 hover:border-blue-200"
                                >
                                    <svg xmlns="http://www.w3.org/2000/svg" className="h-8 w-8 text-blue-600 mb-2" viewBox="0 0 20 20" fill="currentColor">
                                        <path d="M13 6a3 3 0 11-6 0 3 3 0 016 0zM18 8a2 2 0 11-4 0 2 2 0 014 0zM14 15a4 4 0 00-8 0v3h8v-3zM6 8a2 2 0 11-4 0 2 2 0 014 0zM16 18v-3a5.972 5.972 0 00-.75-2.906A3.005 3.005 0 0119 15v3h-3zM4.75 12.094A5.973 5.973 0 004 15v3H1v-3a3 3 0 013.75-2.906z" />
                                    </svg>
                                    <span className="text-sm font-medium text-gray-900">Friend Requests</span>
                                </Link>

                                <Link
                                    href="/events/create"
                                    className="flex flex-col items-center justify-center p-4 border border-gray-200 rounded-lg hover:bg-blue-50 hover:border-blue-200"
                                >
                                    <svg xmlns="http://www.w3.org/2000/svg" className="h-8 w-8 text-blue-600 mb-2" viewBox="0 0 20 20" fill="currentColor">
                                        <path fillRule="evenodd" d="M6 2a1 1 0 00-1 1v1H4a2 2 0 00-2 2v10a2 2 0 002 2h12a2 2 0 002-2V6a2 2 0 00-2-2h-1V3a1 1 0 10-2 0v1H7V3a1 1 0 00-1-1zm0 5a1 1 0 000 2h8a1 1 0 100-2H6z" clipRule="evenodd" />
                                    </svg>
                                    <span className="text-sm font-medium text-gray-900">Create Event</span>
                                </Link>

                                <Link
                                    href="/chat"
                                    className="flex flex-col items-center justify-center p-4 border border-gray-200 rounded-lg hover:bg-blue-50 hover:border-blue-200"
                                >
                                    <svg xmlns="http://www.w3.org/2000/svg" className="h-8 w-8 text-blue-600 mb-2" viewBox="0 0 20 20" fill="currentColor">
                                        <path fillRule="evenodd" d="M18 10c0 3.866-3.582 7-8 7a8.841 8.841 0 01-4.083-.98L2 17l1.338-3.123C2.493 12.767 2 11.434 2 10c0-3.866 3.582-7 8-7s8 3.134 8 7zM7 9H5v2h2V9zm8 0h-2v2h2V9zM9 9h2v2H9V9z" clipRule="evenodd" />
                                    </svg>
                                    <span className="text-sm font-medium text-gray-900">Chat</span>
                                </Link>
                            </div>
                        </div>
                    </div>

                    <div className="bg-white shadow sm:rounded-lg">
                        <div className="px-4 py-5 sm:px-6">
                            <h3 className="text-lg font-medium leading-6 text-gray-900">Your Profile</h3>
                            <p className="mt-1 max-w-2xl text-sm text-gray-500">Personal details and information.</p>
                        </div>
                        <div className="border-t border-gray-200">
                            <dl>
                                <div className="bg-gray-50 px-4 py-5 sm:grid sm:grid-cols-3 sm:gap-4 sm:px-6">
                                    <dt className="text-sm font-medium text-gray-500">Full name</dt>
                                    <dd className="mt-1 text-sm text-gray-900 sm:col-span-2 sm:mt-0">
                                        {user?.firstName} {user?.lastName}
                                    </dd>
                                </div>
                                <div className="bg-white px-4 py-5 sm:grid sm:grid-cols-3 sm:gap-4 sm:px-6">
                                    <dt className="text-sm font-medium text-gray-500">Email address</dt>
                                    <dd className="mt-1 text-sm text-gray-900 sm:col-span-2 sm:mt-0">{user?.email}</dd>
                                </div>
                            </dl>
                        </div>
                    </div>

                    {recentChats.length > 0 && (
                        <div className="mt-6 bg-white shadow sm:rounded-lg">
                            <div className="px-4 py-5 sm:px-6 flex justify-between items-center">
                                <div>
                                    <h3 className="text-lg font-medium leading-6 text-gray-900">Recent Conversations</h3>
                                    <p className="mt-1 max-w-2xl text-sm text-gray-500">Your latest chat activity.</p>
                                </div>
                                <Link
                                    href="/chat"
                                    className="inline-flex items-center px-3 py-1.5 border border-transparent text-sm font-medium rounded-md text-blue-700 bg-blue-100 hover:bg-blue-200 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                >
                                    View All
                                </Link>
                            </div>
                            <div className="border-t border-gray-200">
                                {dataLoading ? (
                                    <div className="flex justify-center items-center py-8">
                                        <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                    </div>
                                ) : (
                                    <ul role="list" className="divide-y divide-gray-200">
                                        {recentChats.map(chat => (
                                            <li key={chat.id} className="px-4 py-4 sm:px-6">
                                                <div className="flex items-center justify-between">
                                                    <p className="text-sm font-medium text-blue-600 truncate">{chat.name}</p>
                                                    {chat.unreadCount && chat.unreadCount > 0 && (
                                                        <div className="ml-2 flex-shrink-0 flex">
                                                            <p className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-red-100 text-red-800">
                                                                {chat.unreadCount} new
                                                            </p>
                                                        </div>
                                                    )}
                                                </div>
                                                <div className="mt-2 sm:flex sm:justify-between">
                                                    <div className="sm:flex">
                                                        <p className="flex items-center text-sm text-gray-500">
                                                            {chat.isGroupChat ? 'Group Chat' : 'Direct Message'}
                                                        </p>
                                                    </div>
                                                    <div className="mt-2 flex items-center text-sm text-gray-500 sm:mt-0">
                                                        <p>
                                                            {chat.lastMessage ? (
                                                                <span className="truncate">{chat.lastMessage.content}</span>
                                                            ) : 'No messages yet'}
                                                        </p>
                                                    </div>
                                                </div>
                                                <div className="mt-2">
                                                    <Link href={`/chat?id=${chat.id}`} className="text-sm text-blue-600 hover:text-blue-800">
                                                        Open conversation →
                                                    </Link>
                                                </div>
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        </div>
                    )}

                    {/* Upcoming Events Section */}
                    <div className="mt-6 bg-white shadow sm:rounded-lg">
                        <div className="px-4 py-5 sm:px-6 flex justify-between items-center">
                            <div>
                                <h3 className="text-lg font-medium leading-6 text-gray-900">Upcoming Events</h3>
                                <p className="mt-1 max-w-2xl text-sm text-gray-500">Events you've registered for.</p>
                            </div>
                            <Link
                                href="/events"
                                className="inline-flex items-center px-3 py-1.5 border border-transparent text-sm font-medium rounded-md text-blue-700 bg-blue-100 hover:bg-blue-200 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                            >
                                View All
                            </Link>
                        </div>
                        <div className="border-t border-gray-200">
                            {dataLoading ? (
                                <div className="flex justify-center items-center py-8">
                                    <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                </div>
                            ) : upcomingEvents.length === 0 ? (
                                <div className="py-6 px-4 text-center">
                                    <p className="text-gray-500 mb-4">You haven't registered for any upcoming events.</p>
                                    <Link
                                        href="/events"
                                        className="inline-flex items-center px-4 py-2 border border-transparent text-sm font-medium rounded-md text-white bg-blue-600 hover:bg-blue-700"
                                    >
                                        Browse Events
                                    </Link>
                                </div>
                            ) : (
                                <ul role="list" className="divide-y divide-gray-200">
                                    {upcomingEvents.slice(0, 3).map(event => (
                                        <li key={event.id} className="px-4 py-4 sm:px-6">
                                            <div className="flex items-center justify-between">
                                                <p className="text-sm font-medium text-blue-600 truncate">{event.title}</p>
                                                <div className="ml-2 flex-shrink-0 flex">
                                                    <p className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-green-100 text-green-800">
                                                        {event.status === 'ACTIVE' ? 'Active' : event.status}
                                                    </p>
                                                </div>
                                            </div>
                                            <div className="mt-2 sm:flex sm:justify-between">
                                                <div className="sm:flex">
                                                    <p className="flex items-center text-sm text-gray-500">
                                                        {event.locationName}
                                                    </p>
                                                </div>
                                                <div className="mt-2 flex items-center text-sm text-gray-500 sm:mt-0">
                                                    <p>
                                                        {new Date(event.startTime).toLocaleDateString()}, {new Date(event.startTime).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
                                                    </p>
                                                </div>
                                            </div>
                                            <div className="mt-2">
                                                <Link href={`/events/${event.id}`} className="text-sm text-blue-600 hover:text-blue-800">
                                                    View details →
                                                </Link>
                                            </div>
                                        </li>
                                    ))}
                                </ul>
                            )}
                        </div>
                    </div>

                    {createdEvents.length > 0 && (
                        <div className="mt-6 bg-white shadow sm:rounded-lg">
                            <div className="px-4 py-5 sm:px-6 flex justify-between items-center">
                                <div>
                                    <h3 className="text-lg font-medium leading-6 text-gray-900">Your Created Events</h3>
                                    <p className="mt-1 max-w-2xl text-sm text-gray-500">Events you're hosting.</p>
                                </div>
                                <Link
                                    href="/events/my-events"
                                    className="inline-flex items-center px-3 py-1.5 border border-transparent text-sm font-medium rounded-md text-blue-700 bg-blue-100 hover:bg-blue-200 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                >
                                    View All
                                </Link>
                            </div>
                            <div className="border-t border-gray-200">
                                <ul role="list" className="divide-y divide-gray-200">
                                    {createdEvents.slice(0, 2).map(event => (
                                        <li key={event.id} className="px-4 py-4 sm:px-6">
                                            <div className="flex items-center justify-between">
                                                <p className="text-sm font-medium text-blue-600 truncate">{event.title}</p>
                                                <div className="ml-2 flex-shrink-0 flex">
                                                    <p className="px-2 inline-flex text-xs leading-5 font-semibold rounded-full bg-purple-100 text-purple-800">
                                                        Creator
                                                    </p>
                                                </div>
                                            </div>
                                            <div className="mt-2 sm:flex sm:justify-between">
                                                <div className="sm:flex">
                                                    <p className="flex items-center text-sm text-gray-500">
                                                        {event.locationName}
                                                    </p>
                                                </div>
                                                <div className="mt-2 flex items-center text-sm text-gray-500 sm:mt-0">
                                                    <p>
                                                        {new Date(event.startTime).toLocaleDateString()}, {new Date(event.startTime).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
                                                    </p>
                                                </div>
                                            </div>
                                            <div className="mt-2">
                                                <Link href={`/events/${event.id}`} className="text-sm text-blue-600 hover:text-blue-800">
                                                    Manage event →
                                                </Link>
                                            </div>
                                        </li>
                                    ))}
                                </ul>
                            </div>
                        </div>
                    )}
                </div>
            </main>
        </div>
    )
}