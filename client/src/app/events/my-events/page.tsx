'use client'

import { useState, useEffect } from 'react'
import { useAuth } from '@/context/AuthContext'
import { eventsApi, EventDto, EventParticipantDto } from '@/lib/api'
import Link from 'next/link'
import { createLogger } from '@/lib/logger'

const logger = createLogger('MyEventsPage')

export default function MyEventsPage() {
    const { user } = useAuth()
    const [createdEvents, setCreatedEvents] = useState<EventDto[]>([])
    const [registeredEvents, setRegisteredEvents] = useState<EventDto[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        const fetchEvents = async () => {
            try {
                setLoading(true)

                const createdResponse = await eventsApi.getCreatedEvents()
                setCreatedEvents(createdResponse.data.content)

                const registeredResponse = await eventsApi.getUserEvents()

                const eventPromises = registeredResponse.data.content.map(async (participant: EventParticipantDto) => {
                    const eventResponse = await eventsApi.getEvent(participant.eventId)
                    return eventResponse.data
                })

                const events = await Promise.all(eventPromises)
                setRegisteredEvents(events)
            } catch (error) {
                logger.error('Failed to fetch events', error)
                setError('Failed to load your events. Please try again.')
            } finally {
                setLoading(false)
            }
        }

        if (user) {
            fetchEvents()
        }
    }, [user])

    if (loading) {
        return (
            <div className="flex justify-center items-center h-96">
                <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-blue-500"></div>
            </div>
        )
    }

    return (
        <div className="min-h-screen bg-gray-50">
        <div className="container mx-auto py-8 px-4">
            <div className="mb-4">
                <Link
                    href="/dashboard"
                    className="inline-flex items-center text-blue-600 hover:text-blue-800"
                >
                    <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 mr-1" viewBox="0 0 20 20" fill="currentColor">
                        <path fillRule="evenodd" d="M9.707 16.707a1 1 0 01-1.414 0l-6-6a1 1 0 010-1.414l6-6a1 1 0 011.414 1.414L5.414 9H17a1 1 0 110 2H5.414l4.293 4.293a1 1 0 010 1.414z" clipRule="evenodd" />
                    </svg>
                    Back to Dashboard
                </Link>
            </div>

            <h1 className="text-2xl font-bold mb-6">My Events</h1>

            {error && (
                <div className="bg-red-100 border-l-4 border-red-500 text-red-700 p-4 mb-6" role="alert">
                    <p>{error}</p>
                </div>
            )}

            <div className="bg-white shadow-md rounded-lg overflow-hidden mb-8">
                <div className="px-6 py-4 border-b border-gray-200">
                    <h2 className="text-xl font-semibold">Events I Created</h2>
                </div>

                {createdEvents.length === 0 ? (
                    <div className="p-6 text-center">
                        <p className="text-gray-500 mb-4">You haven't created any events yet.</p>
                        <Link
                            href="/events/create"
                            className="inline-block px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
                        >
                            Create Your First Event
                        </Link>
                    </div>
                ) : (
                    <ul className="divide-y divide-gray-200">
                        {createdEvents.map(event => (
                            <li key={event.id} className="px-6 py-4 hover:bg-gray-50">
                                <Link href={`/events/${event.id}`} className="flex justify-between items-center">
                                    <div>
                                        <h3 className="text-lg font-medium text-blue-600">{event.title}</h3>
                                        <p className="text-gray-600">
                                            {new Date(event.startTime).toLocaleDateString()} at {new Date(event.startTime).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
                                        </p>
                                        <p className="text-gray-500">{event.locationName}</p>
                                    </div>
                                    <div className="flex items-center">
                    <span className={`px-3 py-1 rounded-full text-sm font-medium ${
                        event.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                            event.status === 'CANCELLED' ? 'bg-red-100 text-red-800' :
                                'bg-gray-100 text-gray-800'
                    }`}>
                      {event.status}
                    </span>
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 ml-3 text-gray-400" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </div>
                                </Link>
                            </li>
                        ))}
                    </ul>
                )}
            </div>

            <div className="bg-white shadow-md rounded-lg overflow-hidden">
                <div className="px-6 py-4 border-b border-gray-200">
                    <h2 className="text-xl font-semibold">Events I'm Attending</h2>
                </div>

                {registeredEvents.length === 0 ? (
                    <div className="p-6 text-center">
                        <p className="text-gray-500 mb-4">You're not registered for any events.</p>
                        <Link
                            href="/events"
                            className="inline-block px-4 py-2 bg-blue-600 text-white rounded-md hover:bg-blue-700"
                        >
                            Find Events to Join
                        </Link>
                    </div>
                ) : (
                    <ul className="divide-y divide-gray-200">
                        {registeredEvents.map(event => (
                            <li key={event.id} className="px-6 py-4 hover:bg-gray-50">
                                <Link href={`/events/${event.id}`} className="flex justify-between items-center">
                                    <div>
                                        <h3 className="text-lg font-medium text-blue-600">{event.title}</h3>
                                        <p className="text-gray-600">
                                            {new Date(event.startTime).toLocaleDateString()} at {new Date(event.startTime).toLocaleTimeString([], {hour: '2-digit', minute:'2-digit'})}
                                        </p>
                                        <p className="text-gray-500">{event.locationName}</p>
                                    </div>
                                    <div className="flex items-center">
                    <span className={`px-3 py-1 rounded-full text-sm font-medium ${
                        event.status === 'ACTIVE' ? 'bg-green-100 text-green-800' :
                            event.status === 'CANCELLED' ? 'bg-red-100 text-red-800' :
                                'bg-gray-100 text-gray-800'
                    }`}>
                      {event.status}
                    </span>
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-5 w-5 ml-3 text-gray-400" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M7.293 14.707a1 1 0 010-1.414L10.586 10 7.293 6.707a1 1 0 011.414-1.414l4 4a1 1 0 010 1.414l-4 4a1 1 0 01-1.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </div>
                                </Link>
                            </li>
                        ))}
                    </ul>
                )}
            </div>
        </div>
        </div>
    )
}