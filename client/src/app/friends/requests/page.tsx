'use client'

import { useAuth } from '@/context/AuthContext'
import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import api, { friendsApi } from '@/lib/api'
import Link from 'next/link'
import { FriendConnectionResponse } from '@/types/friends'
import TabNavigation from '@/components/friends/TabNavigation'
import ReceivedRequestsList from '@/components/friends/ReceivedRequestsList'
import SentRequestsList from '@/components/friends/SentRequestsList'

export default function FriendRequestsPage() {
    const { user, isLoading } = useAuth()
    const router = useRouter()
    const [receivedRequests, setReceivedRequests] = useState<FriendConnectionResponse[]>([])
    const [sentRequests, setSentRequests] = useState<FriendConnectionResponse[]>([])
    const [isLoadingReceived, setIsLoadingReceived] = useState(true)
    const [isLoadingSent, setIsLoadingSent] = useState(true)
    const [error, setError] = useState<string | null>(null)
    const [activeTab, setActiveTab] = useState<'received' | 'sent'>('received')

    useEffect(() => {
        if (!isLoading && !user) {
            router.push('/')
        }
    }, [isLoading, user, router])

    useEffect(() => {
        if (user) {
            fetchReceivedRequests()
            fetchSentRequests()
        }
    }, [user])

    const fetchReceivedRequests = async () => {
        setIsLoadingReceived(true)
        setError(null)
        try {
            const response = await friendsApi.getReceivedRequests(user!.id)
            setReceivedRequests(response.data)
        } catch (err) {
            console.error('Error fetching received requests:', err)
            setError('Failed to load friend requests. Please try again later.')
        } finally {
            setIsLoadingReceived(false)
        }
    }

    const fetchSentRequests = async () => {
        setIsLoadingSent(true)
        try {
            const response = await friendsApi.getSentRequests(user!.id)
            setSentRequests(response.data)
        } catch (err) {
            console.error('Error fetching sent requests:', err)
        } finally {
            setIsLoadingSent(false)
        }
    }

    const handleAcceptRequest = async (connectionId: number) => {
        try {
            await friendsApi.acceptFriendRequest(user!.id, connectionId)
            setReceivedRequests(receivedRequests.filter(request => request.id !== connectionId))
        } catch (err) {
            console.error('Error accepting friend request:', err)
            setError('Failed to accept friend request. Please try again.')
        }
    }

    const handleRejectRequest = async (connectionId: number) => {
        try {
            await friendsApi.rejectFriendRequest(user!.id, connectionId)
            setReceivedRequests(receivedRequests.filter(request => request.id !== connectionId))
        } catch (err) {
            console.error('Error rejecting friend request:', err)
            setError('Failed to reject friend request. Please try again.')
        }
    }

    const handleCancelRequest = async (connectionId: number) => {
        try {
            await friendsApi.cancelFriendRequest(user!.id, connectionId)
            setSentRequests(sentRequests.filter(request => request.id !== connectionId))
        } catch (err) {
            console.error('Error cancelling friend request:', err)
            setError('Failed to cancel friend request. Please try again.')
        }
    }

    if (isLoading) {
        return (
            <div className="min-h-screen flex items-center justify-center">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
            {/* Header */}
            <header className="bg-white shadow">
                <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 flex justify-between items-center">
                    <h1 className="text-3xl font-bold tracking-tight text-gray-900">Friend Requests</h1>
                    <div className="flex items-center space-x-4">
                        <Link href="/dashboard" className="text-sm text-blue-600 hover:text-blue-800">
                            Back to Dashboard
                        </Link>
                    </div>
                </div>
            </header>

            {/* Main Content */}
            <main>
                <div className="mx-auto max-w-7xl py-6 sm:px-6 lg:px-8">
                    <div className="bg-white shadow sm:rounded-lg overflow-hidden">
                        <TabNavigation activeTab="requests" />

                        {error && (
                            <div className="px-4 pt-5 sm:px-6">
                                <div className="bg-red-50 text-red-700 p-4 rounded-md">
                                    {error}
                                </div>
                            </div>
                        )}

                        <div className="px-4 pt-4 sm:px-6">
                            <div className="border-b border-gray-200">
                                <nav className="-mb-px flex" aria-label="Tabs">
                                    <button
                                        className={`${
                                            activeTab === 'received'
                                                ? 'border-blue-500 text-blue-600'
                                                : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
                                        } w-1/2 py-4 px-1 text-center border-b-2 font-medium text-sm`}
                                        onClick={() => setActiveTab('received')}
                                    >
                                        Received{' '}
                                        {receivedRequests.length > 0 && (
                                            <span className="ml-2 bg-blue-100 text-blue-800 py-0.5 px-2 rounded-full text-xs">
                        {receivedRequests.length}
                      </span>
                                        )}
                                    </button>
                                    <button
                                        className={`${
                                            activeTab === 'sent'
                                                ? 'border-blue-500 text-blue-600'
                                                : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300'
                                        } w-1/2 py-4 px-1 text-center border-b-2 font-medium text-sm`}
                                        onClick={() => setActiveTab('sent')}
                                    >
                                        Sent{' '}
                                        {sentRequests.length > 0 && (
                                            <span className="ml-2 bg-gray-100 text-gray-800 py-0.5 px-2 rounded-full text-xs">
                        {sentRequests.length}
                      </span>
                                        )}
                                    </button>
                                </nav>
                            </div>
                        </div>

                        <div className="px-4 py-5 sm:p-6">
                            {activeTab === 'received' ? (
                                isLoadingReceived ? (
                                    <div className="py-10 flex justify-center">
                                        <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                    </div>
                                ) : receivedRequests.length > 0 ? (
                                    <ReceivedRequestsList
                                        requests={receivedRequests}
                                        onAccept={handleAcceptRequest}
                                        onReject={handleRejectRequest}
                                    />
                                ) : (
                                    <div className="text-center py-12 px-4">
                                        <svg
                                            className="mx-auto h-12 w-12 text-gray-400"
                                            fill="none"
                                            viewBox="0 0 24 24"
                                            stroke="currentColor"
                                            aria-hidden="true"
                                        >
                                            <path
                                                strokeLinecap="round"
                                                strokeLinejoin="round"
                                                strokeWidth={2}
                                                d="M19 11H5m14 0a2 2 0 012 2v6a2 2 0 01-2 2H5a2 2 0 01-2-2v-6a2 2 0 012-2m14 0V9a2 2 0 00-2-2M5 11V9a2 2 0 012-2m0 0V5a2 2 0 012-2h6a2 2 0 012 2v2M7 7h10"
                                            />
                                        </svg>
                                        <h3 className="mt-2 text-sm font-medium text-gray-900">No pending requests</h3>
                                        <p className="mt-1 text-sm text-gray-500">You don't have any incoming friend requests at the moment.</p>
                                    </div>
                                )
                            ) : isLoadingSent ? (
                                <div className="py-10 flex justify-center">
                                    <div className="animate-spin rounded-full h-8 w-8 border-t-2 border-b-2 border-blue-500"></div>
                                </div>
                            ) : sentRequests.length > 0 ? (
                                <SentRequestsList
                                    requests={sentRequests}
                                    onCancel={handleCancelRequest}
                                />
                            ) : (
                                <div className="text-center py-12 px-4">
                                    <svg
                                        className="mx-auto h-12 w-12 text-gray-400"
                                        fill="none"
                                        viewBox="0 0 24 24"
                                        stroke="currentColor"
                                        aria-hidden="true"
                                    >
                                        <path
                                            strokeLinecap="round"
                                            strokeLinejoin="round"
                                            strokeWidth={2}
                                            d="M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z"
                                        />
                                    </svg>
                                    <h3 className="mt-2 text-sm font-medium text-gray-900">No sent requests</h3>
                                    <p className="mt-1 text-sm text-gray-500">You haven't sent any friend requests yet.</p>
                                    <div className="mt-6">
                                        <Link
                                            href="/friends/search"
                                            className="inline-flex items-center px-4 py-2 border border-transparent shadow-sm text-sm font-medium rounded-md text-white bg-blue-600 hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-blue-500"
                                        >
                                            Find Friends
                                        </Link>
                                    </div>
                                </div>
                            )}
                        </div>
                    </div>
                </div>
            </main>
        </div>
    )
}