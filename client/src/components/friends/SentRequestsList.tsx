import { FriendConnectionResponse } from '@/types/friends';
import Image from 'next/image';

interface SentRequestsListProps {
    requests: FriendConnectionResponse[];
    onCancel: (connectionId: number) => Promise<void>;
}

export default function SentRequestsList({ requests, onCancel }: SentRequestsListProps) {
    const sortedRequests = [...requests].sort(
        (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
    );

    const formatDate = (dateString: string) => {
        const date = new Date(dateString);
        return new Intl.DateTimeFormat('en-US', {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        }).format(date);
    };

    const formatTimeAgo = (dateString: string) => {
        const date = new Date(dateString);
        const now = new Date();
        const diffSeconds = Math.floor((now.getTime() - date.getTime()) / 1000);

        if (diffSeconds < 60) {
            return 'just now';
        } else if (diffSeconds < 3600) {
            const minutes = Math.floor(diffSeconds / 60);
            return `${minutes} ${minutes === 1 ? 'minute' : 'minutes'} ago`;
        } else if (diffSeconds < 86400) {
            const hours = Math.floor(diffSeconds / 3600);
            return `${hours} ${hours === 1 ? 'hour' : 'hours'} ago`;
        } else if (diffSeconds < 604800) {
            const days = Math.floor(diffSeconds / 86400);
            return `${days} ${days === 1 ? 'day' : 'days'} ago`;
        } else {
            return formatDate(dateString);
        }
    };

    return (
        <ul role="list" className="divide-y divide-gray-200">
            {sortedRequests.map((request) => (
                <li key={request.id} className="py-4">
                    <div className="flex items-center space-x-4">
                        <div className="flex-shrink-0">
                            {request.addresseeProfilePictureUrl ? (
                                <Image
                                    className="h-10 w-10 rounded-full object-cover"
                                    src={request.addresseeProfilePictureUrl}
                                    alt={`${request.addresseeFirstName} ${request.addresseeLastName}`}
                                    width={40}
                                    height={40}
                                />
                            ) : (
                                <div className="h-10 w-10 rounded-full bg-gray-200 flex items-center justify-center">
                  <span className="text-gray-500 font-medium text-sm">
                    {request.addresseeFirstName.charAt(0)}
                      {request.addresseeLastName.charAt(0)}
                  </span>
                                </div>
                            )}
                        </div>
                        <div className="min-w-0 flex-1">
                            <p className="text-sm font-medium text-gray-900">
                                {request.addresseeFirstName} {request.addresseeLastName}
                            </p>
                            <p className="text-sm text-gray-500 truncate">{request.addresseeEmail}</p>
                            <div className="mt-1 flex items-center">
                <span className="inline-flex items-center px-2 py-0.5 rounded text-xs font-medium bg-yellow-100 text-yellow-800">
                  Pending
                </span>
                                <span className="ml-2 text-xs text-gray-400">
                  Sent {formatTimeAgo(request.createdAt.toString())}
                </span>
                            </div>
                        </div>
                        <div>
                            <button
                                onClick={() => onCancel(request.id)}
                                className="inline-flex items-center px-3 py-1.5 border border-gray-300 shadow-sm text-xs font-medium rounded-md text-gray-700 bg-white hover:bg-gray-50 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-gray-500"
                            >
                                Cancel
                            </button>
                        </div>
                    </div>
                </li>
            ))}
        </ul>
    );
}