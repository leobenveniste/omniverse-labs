import 'package:cloud_firestore/cloud_firestore.dart';

/// Modelo de una alerta de ayuda urgente enviada por un miembro del staff
/// durante un evento en curso.
class HelpAlertModel {
  static const String statusActive = 'active';
  static const String statusResolved = 'resolved';

  final String id;
  final String eventId;
  final String eventName;
  final String senderId;
  final String senderName;
  final String? partnerName;
  final String? note;
  final String status;
  final List<String> respondingUserIds;
  final List<String> respondingUserNames;
  final String? resolvedByUserId;
  final String? resolvedByUserName;
  final DateTime createdAt;
  final DateTime? resolvedAt;

  const HelpAlertModel({
    required this.id,
    required this.eventId,
    required this.eventName,
    required this.senderId,
    required this.senderName,
    this.partnerName,
    this.note,
    this.status = statusActive,
    this.respondingUserIds = const [],
    this.respondingUserNames = const [],
    this.resolvedByUserId,
    this.resolvedByUserName,
    required this.createdAt,
    this.resolvedAt,
  });

  bool get isActive => status == statusActive;
  bool get isResolved => status == statusResolved;

  bool isUserResponding(String userId) => respondingUserIds.contains(userId);

  HelpAlertModel copyWith({
    String? note,
    String? status,
    List<String>? respondingUserIds,
    List<String>? respondingUserNames,
    String? resolvedByUserId,
    String? resolvedByUserName,
    DateTime? resolvedAt,
  }) {
    return HelpAlertModel(
      id: id,
      eventId: eventId,
      eventName: eventName,
      senderId: senderId,
      senderName: senderName,
      partnerName: partnerName,
      note: note ?? this.note,
      status: status ?? this.status,
      respondingUserIds: respondingUserIds ?? this.respondingUserIds,
      respondingUserNames: respondingUserNames ?? this.respondingUserNames,
      resolvedByUserId: resolvedByUserId ?? this.resolvedByUserId,
      resolvedByUserName: resolvedByUserName ?? this.resolvedByUserName,
      createdAt: createdAt,
      resolvedAt: resolvedAt ?? this.resolvedAt,
    );
  }

  Map<String, dynamic> toJson() {
    return {
      'id': id,
      'eventId': eventId,
      'eventName': eventName,
      'senderId': senderId,
      'senderName': senderName,
      if (partnerName != null) 'partnerName': partnerName,
      if (note != null) 'note': note,
      'status': status,
      'respondingUserIds': respondingUserIds,
      'respondingUserNames': respondingUserNames,
      if (resolvedByUserId != null) 'resolvedByUserId': resolvedByUserId,
      if (resolvedByUserName != null) 'resolvedByUserName': resolvedByUserName,
      'createdAt': createdAt.toIso8601String(),
      if (resolvedAt != null) 'resolvedAt': resolvedAt!.toIso8601String(),
    };
  }

  factory HelpAlertModel.fromJson(Map<String, dynamic> map) {
    return HelpAlertModel(
      id: (map['id'] ?? '').toString(),
      eventId: (map['eventId'] ?? '').toString(),
      eventName: (map['eventName'] ?? '').toString(),
      senderId: (map['senderId'] ?? '').toString(),
      senderName: (map['senderName'] ?? '').toString(),
      partnerName: map['partnerName']?.toString(),
      note: map['note']?.toString(),
      status: (map['status'] ?? statusActive).toString(),
      respondingUserIds: List<String>.from(map['respondingUserIds'] ?? []),
      respondingUserNames: List<String>.from(map['respondingUserNames'] ?? []),
      resolvedByUserId: map['resolvedByUserId']?.toString(),
      resolvedByUserName: map['resolvedByUserName']?.toString(),
      createdAt: _parseDate(map['createdAt']) ?? DateTime.now(),
      resolvedAt: _parseDate(map['resolvedAt']),
    );
  }

  static DateTime? _parseDate(dynamic value) {
    if (value == null) return null;
    if (value is Timestamp) return value.toDate();
    if (value is DateTime) return value;
    if (value is String && value.isNotEmpty) {
      return DateTime.tryParse(value);
    }
    return null;
  }
}
