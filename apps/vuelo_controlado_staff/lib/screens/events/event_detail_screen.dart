import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import 'package:url_launcher/url_launcher.dart';
import '../../models/event_model.dart';
import '../../models/user_model.dart';
import '../../services/auth_service.dart';
import '../../services/event_service.dart';
import '../../services/case_service.dart';
import '../../theme/app_theme.dart';
import '../../widgets/app_header.dart';
import '../../widgets/event_banner_image.dart';
import '../../widgets/motion_components.dart';
import '../cases/case_form_screen.dart';
import '../cases/event_cases_screen.dart';
import 'create_event_screen.dart';
import 'event_unified_report_screen.dart';
import '../../widgets/whatsapp_icon.dart';

class EventDetailScreen extends StatefulWidget {
  final String eventId;
  final VoidCallback? onBack;
  final void Function(EventModel)? onOpenCaseForm;

  const EventDetailScreen({
    super.key,
    required this.eventId,
    this.onBack,
    this.onOpenCaseForm,
  });

  @override
  State<EventDetailScreen> createState() => _EventDetailScreenState();
}

class _EventDetailScreenState extends State<EventDetailScreen> {
  bool _isTogglingStaff = false;
  bool _isDeleting = false;
  int _staffSegment = 0; // 0: Confirmados, 1: Pendientes

  String _formatDetailDate(DateTime date) {
    try {
      final formatter = DateFormat('EEEE d \'de\' MMMM \'de\' yyyy', 'es');
      final formatted = formatter.format(date);
      if (formatted.isNotEmpty) {
        return formatted[0].toUpperCase() + formatted.substring(1);
      }
      return formatted;
    } catch (_) {
      return '${date.day}/${date.month}/${date.year}';
    }
  }

  Future<void> _openGoogleMaps(String location, String? address) async {
    HapticFeedback.lightImpact();
    final query = (address != null && address.trim().isNotEmpty)
        ? '$location, $address'
        : location;
    final encoded = Uri.encodeComponent(query);
    final webUri =
        Uri.parse('https://www.google.com/maps/search/?api=1&query=$encoded');
    final geoUri = Uri.parse('geo:0,0?q=$encoded');

    try {
      bool launched = false;
      try {
        launched =
            await launchUrl(geoUri, mode: LaunchMode.externalApplication);
      } catch (_) {}

      if (!launched) {
        try {
          launched =
              await launchUrl(webUri, mode: LaunchMode.externalApplication);
        } catch (_) {}
      }

      if (!launched) {
        try {
          launched = await launchUrl(webUri, mode: LaunchMode.platformDefault);
        } catch (_) {}
      }

      if (!launched && mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('No se pudo abrir el mapa.'),
            backgroundColor: AppTheme.errorRed,
          ),
        );
      }
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('No se pudo abrir el mapa.'),
            backgroundColor: AppTheme.errorRed,
          ),
        );
      }
    }
  }

  void _handleBack() {
    HapticFeedback.selectionClick();
    if (widget.onBack != null) {
      widget.onBack!();
    } else {
      Navigator.of(context).maybePop();
    }
  }

  Future<void> _launchWhatsApp(String phone) async {
    final cleanPhone = phone.replaceAll(RegExp(r'[^0-9]'), '');
    if (cleanPhone.isEmpty) return;
    final uri = Uri.parse('https://wa.me/$cleanPhone');
    try {
      await launchUrl(uri, mode: LaunchMode.externalApplication);
    } catch (e) {
      debugPrint('Error launching WhatsApp: $e');
    }
  }

  Future<void> _toggleStaffMembership(
    EventModel event,
    UserModel currentUser,
    bool isStaff,
  ) async {
    if (_isTogglingStaff) return;
    HapticFeedback.mediumImpact();
    final eventService = context.read<EventService>();

    if (isStaff) {
      final confirm = await showDialog<bool>(
        context: context,
        builder: (ctx) => AlertDialog(
          title: const Text('Bajarse del Evento'),
          content: const Text(
            '¿Estás seguro de que querés bajarte de este evento?',
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(ctx).pop(false),
              child: const Text('Cancelar'),
            ),
            FilledButton(
              style: FilledButton.styleFrom(
                backgroundColor: AppTheme.errorRed,
                foregroundColor: Colors.white,
                minimumSize: const Size(0, 44),
              ),
              onPressed: () => Navigator.of(ctx).pop(true),
              child: const Text('Bajarse'),
            ),
          ],
        ),
      );
      if (confirm != true || !mounted) return;
      setState(() => _isTogglingStaff = true);
      await eventService.leaveEvent(event.id, currentUser.id);
      if (mounted) {
        setState(() => _isTogglingStaff = false);
      }
    } else {
      setState(() => _isTogglingStaff = true);
      final messenger = ScaffoldMessenger.of(context);
      await eventService.joinEvent(event.id, currentUser.id);
      if (!mounted) return;
      setState(() => _isTogglingStaff = false);
      messenger.showSnackBar(
        const SnackBar(
          content: Text('✓ ¡Te anotaste en este evento! Quedó pendiente de confirmación.'),
          backgroundColor: AppTheme.neonGreen,
        ),
      );
    }
  }

  Future<void> _confirmRemoveStaffMember(
    EventModel event,
    UserModel member,
    UserModel currentUser,
  ) async {
    final confirm = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Sacar del Evento'),
        content: Text(
          '¿Estás seguro de que querés sacar a ${member.fullName} de este evento?',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(
              backgroundColor: AppTheme.errorRed,
              foregroundColor: Colors.white,
              minimumSize: const Size(0, 44),
            ),
            onPressed: () => Navigator.of(ctx).pop(true),
            child: const Text('Sacar'),
          ),
        ],
      ),
    );

    if (confirm == true && mounted) {
      final ok = await context.read<EventService>().removeStaffMember(
            eventId: event.id,
            userId: member.id,
            currentUser: currentUser,
          );
      if (ok && mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('✓ Se removió a ${member.fullName} del evento.'),
            backgroundColor: AppTheme.neonGreen,
          ),
        );
      }
    }
  }

  Future<void> _openEditEvent(BuildContext context, EventModel event) async {
    HapticFeedback.lightImpact();
    await Navigator.of(context).push(
      MaterialPageRoute(
        builder: (_) => CreateEventScreen(event: event),
      ),
    );
  }

  Future<void> _confirmDeleteEvent(
    BuildContext context,
    EventModel event,
    UserModel currentUser,
  ) async {
    if (_isDeleting) return;
    final confirm = await showDialog<bool>(
      context: context,
      builder: (ctx) {
        final theme = Theme.of(ctx);
        return AlertDialog(
          title: const Row(
            children: [
              Icon(Icons.warning_amber_rounded, color: AppTheme.errorRed),
              SizedBox(width: 8),
              Text('Eliminar Evento'),
            ],
          ),
          content: Text(
            '¿Estás seguro de que querés eliminar permanentemente el evento "${event.name}"?\nEsta acción no se puede deshacer.',
            style: TextStyle(
              color: theme.colorScheme.onSurface.withValues(alpha: 0.8),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(ctx).pop(false),
              child: const Text('Cancelar'),
            ),
            FilledButton(
              style: FilledButton.styleFrom(
                backgroundColor: AppTheme.errorRed,
                foregroundColor: Colors.white,
                minimumSize: const Size(0, 44),
              ),
              onPressed: () => Navigator.of(ctx).pop(true),
              child: const Text('Eliminar'),
            ),
          ],
        );
      },
    );

    if (confirm == true && context.mounted) {
      setState(() => _isDeleting = true);
      final eventService = context.read<EventService>();
      final success = await eventService.deleteEvent(event.id, currentUser);
      if (mounted && context.mounted) {
        setState(() => _isDeleting = false);
        if (success) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text('✓ Evento eliminado correctamente'),
              backgroundColor: AppTheme.neonGreen,
            ),
          );
          _handleBack();
        } else {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(
              content: Text('No tenés permisos para eliminar este evento.'),
              backgroundColor: AppTheme.errorRed,
            ),
          );
        }
      }
    }
  }

  Future<void> _showAddPairDialog(
    BuildContext context,
    EventModel event,
    List<UserModel> staffUsers,
    UserModel currentUser, {
    String? preselectedUserId,
  }) async {
    // Filtrar miembros anotados que aún no tienen pareja asignada
    final availableUsers =
        staffUsers.where((u) => event.getPairForUser(u.id) == null).toList();

    if (availableUsers.length < 2) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'Se requieren al menos 2 miembros del staff sin pareja asignada para armar una nueva pareja.',
          ),
          backgroundColor: AppTheme.amberWarning,
        ),
      );
      return;
    }

    String? selectedUser1Id;
    if (preselectedUserId != null &&
        availableUsers.any((u) => u.id == preselectedUserId)) {
      selectedUser1Id = preselectedUserId;
    } else {
      selectedUser1Id = availableUsers[0].id;
    }

    final candidateUser2 =
        availableUsers.where((u) => u.id != selectedUser1Id).toList();
    String? selectedUser2Id =
        candidateUser2.isNotEmpty ? candidateUser2[0].id : null;
    final theme = Theme.of(context);
    final textPrimary = AppTheme.textPrimaryColor(context);

    await showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: theme.colorScheme.surface,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (ctx) {
        return StatefulBuilder(
          builder: (modalCtx, setModalState) {
            final remainingUsers =
                availableUsers.where((u) => u.id != selectedUser1Id).toList();
            if (!remainingUsers.any((u) => u.id == selectedUser2Id)) {
              selectedUser2Id =
                  remainingUsers.isNotEmpty ? remainingUsers.first.id : null;
            }

            return Padding(
              padding: EdgeInsets.only(
                bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
                left: 20,
                right: 20,
                top: 12,
              ),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Center(
                    child: Container(
                      width: 40,
                      height: 4,
                      decoration: BoxDecoration(
                        color:
                            theme.colorScheme.onSurface.withValues(alpha: 0.25),
                        borderRadius: BorderRadius.circular(2),
                      ),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Row(
                    children: [
                      IconButton(
                        style: AppTheme.headerIconButtonStyle(ctx),
                        icon: const Icon(Icons.close, size: 20),
                        tooltip: 'Cerrar',
                        onPressed: () => Navigator.of(ctx).pop(),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Text(
                          'Armar Pareja de Guardia / Ronda',
                          style: TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w900,
                            color: textPrimary,
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  Text(
                    'Seleccioná los 2 miembros del staff que formarán la pareja para las rondas de este evento:',
                    style: TextStyle(
                      fontSize: 13,
                      color: AppTheme.textSecondaryColor(ctx),
                    ),
                  ),
                  const SizedBox(height: 16),
                  // Selector Miembro 1
                  DropdownButtonFormField<String>(
                    initialValue: selectedUser1Id,
                    decoration: const InputDecoration(
                      labelText: 'Primer Miembro',
                      prefixIcon: Icon(Icons.person_rounded),
                    ),
                    items: availableUsers.map((u) {
                      return DropdownMenuItem(
                        value: u.id,
                        child: Text(u.fullName),
                      );
                    }).toList(),
                    onChanged: (val) {
                      if (val != null) {
                        setModalState(() {
                          selectedUser1Id = val;
                        });
                      }
                    },
                  ),
                  const SizedBox(height: 16),
                  // Selector Miembro 2
                  DropdownButtonFormField<String>(
                    initialValue: selectedUser2Id,
                    decoration: const InputDecoration(
                      labelText: 'Segundo Miembro (Pareja)',
                      prefixIcon: Icon(Icons.people_outline_rounded),
                    ),
                    items: remainingUsers.map((u) {
                      return DropdownMenuItem(
                        value: u.id,
                        child: Text(u.fullName),
                      );
                    }).toList(),
                    onChanged: (val) {
                      if (val != null) {
                        setModalState(() {
                          selectedUser2Id = val;
                        });
                      }
                    },
                  ),
                  const SizedBox(height: 24),
                  FilledButton.icon(
                    style: FilledButton.styleFrom(
                      backgroundColor: AppTheme.primaryColor(ctx),
                      foregroundColor: AppTheme.onPrimaryColor(ctx),
                      minimumSize: const Size.fromHeight(48),
                    ),
                    onPressed: (selectedUser1Id == null ||
                            selectedUser2Id == null ||
                            selectedUser1Id == selectedUser2Id)
                        ? null
                        : () async {
                            HapticFeedback.mediumImpact();
                            final u1 = availableUsers
                                .firstWhere((u) => u.id == selectedUser1Id);
                            final u2 = availableUsers
                                .firstWhere((u) => u.id == selectedUser2Id);
                            final eventService = context.read<EventService>();
                            final ok = await eventService.addEventPair(
                              eventId: event.id,
                              user1Id: u1.id,
                              user1Name: u1.fullName,
                              user2Id: u2.id,
                              user2Name: u2.fullName,
                              currentUser: currentUser,
                            );
                            if (ctx.mounted) {
                              Navigator.of(ctx).pop();
                              if (ok && context.mounted) {
                                ScaffoldMessenger.of(context).showSnackBar(
                                  SnackBar(
                                    content: Text(
                                        '✓ Pareja armada: ${u1.fullName} & ${u2.fullName}'),
                                    backgroundColor: AppTheme.neonGreen,
                                  ),
                                );
                              }
                            }
                          },
                    icon: const Icon(Icons.link_rounded),
                    label: const Text('Guardar Pareja'),
                  ),
                ],
              ),
            );
          },
        );
      },
    );
  }

  Future<void> _showAddRoundBottomSheet(
    BuildContext context,
    EventModel event,
    UserModel currentUser,
  ) async {
    final theme = Theme.of(context);
    final textPrimary = AppTheme.textPrimaryColor(context);
    final textSecondary = AppTheme.textSecondaryColor(context);
    final assignedPair = event.getPairForUser(currentUser.id);
    final partnerName = assignedPair?.getPartnerName(currentUser.id);

    int detectedCases = 0;
    int calls = 0;
    final observationsController = TextEditingController();
    bool isSaving = false;

    await showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      backgroundColor: theme.colorScheme.surface,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(24)),
      ),
      builder: (ctx) {
        return StatefulBuilder(
          builder: (modalCtx, setModalState) {
            return Padding(
              padding: EdgeInsets.only(
                bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
                left: 20,
                right: 20,
                top: 12,
              ),
              child: SingleChildScrollView(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Center(
                      child: Container(
                        width: 40,
                        height: 4,
                        decoration: BoxDecoration(
                          color:
                              theme.colorScheme.onSurface.withValues(alpha: 0.25),
                          borderRadius: BorderRadius.circular(2),
                        ),
                      ),
                    ),
                    const SizedBox(height: 16),
                    Row(
                      children: [
                        IconButton(
                          style: AppTheme.headerIconButtonStyle(ctx),
                          icon: const Icon(Icons.close, size: 20),
                          tooltip: 'Cerrar',
                          onPressed:
                              isSaving ? null : () => Navigator.of(ctx).pop(),
                        ),
                        const SizedBox(width: 12),
                        Expanded(
                          child: Text(
                            'Registrar Ronda de Guardia',
                            style: TextStyle(
                              fontSize: 16,
                              fontWeight: FontWeight.w900,
                              color: textPrimary,
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 16),

                    // Tarjeta de Identificación del Miembro y Pareja
                    Container(
                      padding: const EdgeInsets.all(12),
                      decoration: BoxDecoration(
                        color: AppTheme.surfaceContainer(ctx),
                        borderRadius: BorderRadius.circular(16),
                        border: Border.all(color: AppTheme.borderColor(ctx)),
                      ),
                      child: Row(
                        children: [
                          Icon(
                            Icons.badge_outlined,
                            size: 22,
                            color: AppTheme.primaryColor(ctx),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  currentUser.fullName,
                                  style: TextStyle(
                                    fontSize: 14,
                                    fontWeight: FontWeight.w700,
                                    color: textPrimary,
                                  ),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  partnerName != null
                                      ? 'Pareja de ronda: $partnerName'
                                      : 'Sin pareja de ronda asignada',
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w500,
                                    color: partnerName != null
                                        ? AppTheme.neonGreen
                                        : textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(height: 20),

                    // Contadores de Rondas (Casos Detectados y Llamados)
                    Row(
                      children: [
                        // Casos Detectados
                        Expanded(
                          child: Container(
                            padding: const EdgeInsets.symmetric(
                                horizontal: 12, vertical: 12),
                            decoration: BoxDecoration(
                              color: AppTheme.surfaceContainer(ctx),
                              borderRadius: BorderRadius.circular(16),
                              border:
                                  Border.all(color: AppTheme.borderColor(ctx)),
                            ),
                            child: Column(
                              children: [
                                Text(
                                  'Casos Detectados',
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w700,
                                    color: textSecondary,
                                  ),
                                ),
                                const SizedBox(height: 8),
                                Row(
                                  mainAxisAlignment:
                                      MainAxisAlignment.spaceBetween,
                                  children: [
                                    IconButton(
                                      style:
                                          AppTheme.headerIconButtonStyle(ctx),
                                      icon: const Icon(Icons.remove, size: 18),
                                      onPressed: (detectedCases > 0 && !isSaving)
                                          ? () {
                                              HapticFeedback.selectionClick();
                                              setModalState(
                                                  () => detectedCases--);
                                            }
                                          : null,
                                    ),
                                    Text(
                                      '$detectedCases',
                                      style: const TextStyle(
                                        fontSize: 22,
                                        fontWeight: FontWeight.w900,
                                        color: AppTheme.neonGreen,
                                      ),
                                    ),
                                    IconButton(
                                      style:
                                          AppTheme.headerIconButtonStyle(ctx),
                                      icon: const Icon(Icons.add, size: 18),
                                      onPressed: !isSaving
                                          ? () {
                                              HapticFeedback.selectionClick();
                                              setModalState(
                                                  () => detectedCases++);
                                            }
                                          : null,
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                        ),
                        const SizedBox(width: 12),

                        // Llamados
                        Expanded(
                          child: Container(
                            padding: const EdgeInsets.symmetric(
                                horizontal: 12, vertical: 12),
                            decoration: BoxDecoration(
                              color: AppTheme.surfaceContainer(ctx),
                              borderRadius: BorderRadius.circular(16),
                              border:
                                  Border.all(color: AppTheme.borderColor(ctx)),
                            ),
                            child: Column(
                              children: [
                                Text(
                                  'Llamados',
                                  style: TextStyle(
                                    fontSize: 12,
                                    fontWeight: FontWeight.w700,
                                    color: textSecondary,
                                  ),
                                ),
                                const SizedBox(height: 8),
                                Row(
                                  mainAxisAlignment:
                                      MainAxisAlignment.spaceBetween,
                                  children: [
                                    IconButton(
                                      style:
                                          AppTheme.headerIconButtonStyle(ctx),
                                      icon: const Icon(Icons.remove, size: 18),
                                      onPressed: (calls > 0 && !isSaving)
                                          ? () {
                                              HapticFeedback.selectionClick();
                                              setModalState(() => calls--);
                                            }
                                          : null,
                                    ),
                                    Text(
                                      '$calls',
                                      style: const TextStyle(
                                        fontSize: 22,
                                        fontWeight: FontWeight.w900,
                                        color: AppTheme.skyBlue,
                                      ),
                                    ),
                                    IconButton(
                                      style:
                                          AppTheme.headerIconButtonStyle(ctx),
                                      icon: const Icon(Icons.add, size: 18),
                                      onPressed: !isSaving
                                          ? () {
                                              HapticFeedback.selectionClick();
                                              setModalState(() => calls++);
                                            }
                                          : null,
                                    ),
                                  ],
                                ),
                              ],
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 20),

                    // Observaciones del recorrido
                    Text(
                      'Observaciones del Recorrido',
                      style: TextStyle(
                        fontSize: 13,
                        fontWeight: FontWeight.w700,
                        color: textPrimary,
                      ),
                    ),
                    const SizedBox(height: 8),
                    TextFormField(
                      controller: observationsController,
                      enabled: !isSaving,
                      maxLines: 3,
                      decoration: const InputDecoration(
                        hintText:
                            'Ej: Ronda general por pista y sector de hidratación. El público se encuentra receptivo.',
                      ),
                    ),
                    const SizedBox(height: 24),

                    // Botón Guardar
                    PressableScale(
                      onTap: isSaving
                          ? null
                          : () async {
                              HapticFeedback.mediumImpact();
                              setModalState(() => isSaving = true);
                              final eventService =
                                  context.read<EventService>();
                              final ok = await eventService.addEventRoundLog(
                                eventId: event.id,
                                detectedCasesCount: detectedCases,
                                callsCount: calls,
                                observations: observationsController.text,
                                currentUser: currentUser,
                              );
                              if (ctx.mounted) {
                                setModalState(() => isSaving = false);
                                Navigator.of(ctx).pop();
                                if (ok && context.mounted) {
                                  ScaffoldMessenger.of(context).showSnackBar(
                                    const SnackBar(
                                      content: Text(
                                          '✓ Ronda registrada exitosamente.'),
                                      backgroundColor: AppTheme.neonGreen,
                                    ),
                                  );
                                }
                              }
                            },
                      child: FilledButton.icon(
                        style: FilledButton.styleFrom(
                          backgroundColor: AppTheme.primaryColor(ctx),
                          foregroundColor: AppTheme.onPrimaryColor(ctx),
                          minimumSize: const Size.fromHeight(48),
                        ),
                        onPressed: isSaving
                            ? null
                            : () async {
                                HapticFeedback.mediumImpact();
                                setModalState(() => isSaving = true);
                                final eventService =
                                    context.read<EventService>();
                                final ok = await eventService.addEventRoundLog(
                                  eventId: event.id,
                                  detectedCasesCount: detectedCases,
                                  callsCount: calls,
                                  observations: observationsController.text,
                                  currentUser: currentUser,
                                );
                                if (ctx.mounted) {
                                  setModalState(() => isSaving = false);
                                  Navigator.of(ctx).pop();
                                  if (ok && context.mounted) {
                                    ScaffoldMessenger.of(context).showSnackBar(
                                      const SnackBar(
                                        content: Text(
                                            '✓ Ronda registrada exitosamente.'),
                                        backgroundColor: AppTheme.neonGreen,
                                      ),
                                    );
                                  }
                                }
                              },
                        icon: isSaving
                            ? const SizedBox(
                                width: 16,
                                height: 16,
                                child: CircularProgressIndicator(
                                  strokeWidth: 2,
                                  color: Colors.black,
                                ),
                              )
                            : const Icon(Icons.check_circle_outline_rounded),
                        label: Text(
                            isSaving ? 'Guardando...' : 'Guardar Ronda'),
                      ),
                    ),
                  ],
                ),
              ),
            );
          },
        );
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final authService = context.watch<AuthService>();
    final eventService = context.watch<EventService>();
    final caseService = context.watch<CaseService>();
    final currentUser = authService.currentUser;

    final event = eventService.getEventById(widget.eventId);
    if (event == null) {
      return PopScope(
        canPop: false,
        onPopInvokedWithResult: (didPop, _) {
          if (!didPop) _handleBack();
        },
        child: Scaffold(
          backgroundColor: Colors.transparent,
          appBar: AppBar(
            titleSpacing: 8,
            leading: Padding(
              padding: const EdgeInsets.only(left: 8),
              child: IconButton(
                style: AppTheme.headerIconButtonStyle(context),
                icon: const Icon(Icons.arrow_back_rounded, size: 20),
                tooltip: 'Volver',
                onPressed: _handleBack,
              ),
            ),
            title: const AppHeaderTitle(title: 'Evento'),
          ),
          body: Center(
            child: Text(
              'Evento no encontrado o eliminado.',
              style: TextStyle(color: AppTheme.textSecondaryColor(context)),
            ),
          ),
        ),
      );
    }

    final isStaff = currentUser != null && event.isUserInStaff(currentUser.id);
    final canManageEventClose = currentUser != null &&
        (currentUser.isSuperAdmin ||
            currentUser.hasRole(AppRoles.organizacion) ||
            currentUser.hasRole(AppRoles.produccion));
    final canManagePairs = canManageEventClose;
    final canManageStaff = currentUser != null &&
        (currentUser.isSuperAdmin ||
            currentUser.hasRole(AppRoles.organizacion) ||
            currentUser.hasRole(AppRoles.produccion) ||
            currentUser.hasRole(AppRoles.rrhh));
    final isStarted = event.hasStarted;
    final cases = caseService.getCasesForEvent(event.id);
    final primary = AppTheme.primaryColor(context);
    final textPrimary = AppTheme.textPrimaryColor(context);
    final textSecondary = AppTheme.textSecondaryColor(context);
    final surfaceContainer = AppTheme.surfaceContainer(context);
    final borderColor = AppTheme.borderColor(context);

    // Buscar datos de miembros sumados
    final allUsers = authService.users;
    final staffUsers =
        allUsers.where((u) => event.staffIds.contains(u.id)).toList();

    return PopScope(
      canPop: false,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _handleBack();
      },
      child: Scaffold(
        backgroundColor: Colors.transparent,
        appBar: AppBar(
          titleSpacing: 8,
          leading: Padding(
            padding: const EdgeInsets.only(left: 8),
            child: IconButton(
              style: AppTheme.headerIconButtonStyle(context),
              icon: const Icon(Icons.arrow_back_rounded, size: 20),
              tooltip: 'Volver',
              onPressed: _handleBack,
            ),
          ),
          title: const AppHeaderTitle(title: 'Evento'),
          actions: [
            if (currentUser != null && !isStaff)
              FilledButton(
                style: AppTheme.headerActionButtonStyle(
                  context,
                  isFilled: true,
                ),
                onPressed: _isTogglingStaff
                    ? null
                    : () => _toggleStaffMembership(event, currentUser, false),
                child: AnimatedSwitcher(
                  duration: const Duration(milliseconds: 200),
                  child: _isTogglingStaff
                      ? SizedBox(
                          key: const ValueKey('staff_loading'),
                          width: 18,
                          height: 18,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            strokeCap: StrokeCap.round,
                            color: AppTheme.onPrimaryColor(context),
                          ),
                        )
                      : const Row(
                          key: ValueKey('staff_state_false'),
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Icon(Icons.person_add_rounded, size: 16),
                            SizedBox(width: 8),
                            Text('Sumarme'),
                          ],
                        ),
                ),
              ),
            if (currentUser != null && currentUser.canCreateEvents) ...[
              const SizedBox(width: 8),
              PopupMenuButton<String>(
                tooltip: 'Opciones del Evento',
                style: AppTheme.headerIconButtonStyle(context),
                icon: _isDeleting
                    ? SizedBox(
                        width: 18,
                        height: 18,
                        child: CircularProgressIndicator(
                          strokeWidth: 2,
                          strokeCap: StrokeCap.round,
                          color: primary,
                        ),
                      )
                    : const Icon(Icons.more_vert_rounded, size: 20),
                onSelected: (value) {
                  if (value == 'edit') {
                    _openEditEvent(context, event);
                  } else if (value == 'delete') {
                    _confirmDeleteEvent(context, event, currentUser);
                  }
                },
                itemBuilder: (ctx) => [
                  PopupMenuItem<String>(
                    value: 'edit',
                    child: Row(
                      children: [
                        Icon(Icons.edit_outlined, size: 18, color: primary),
                        const SizedBox(width: 12),
                        const Text(
                          'Editar Evento',
                          style: TextStyle(
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ],
                    ),
                  ),
                  const PopupMenuItem<String>(
                    value: 'delete',
                    child: Row(
                      children: [
                        Icon(
                          Icons.delete_outline_rounded,
                          size: 18,
                          color: AppTheme.errorRed,
                        ),
                        SizedBox(width: 12),
                        Text(
                          'Eliminar Evento',
                          style: TextStyle(
                            fontSize: 14,
                            fontWeight: FontWeight.w700,
                            color: AppTheme.errorRed,
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ],
          ],
        ),
        body: Align(
          alignment: Alignment.topCenter,
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 720),
            child: SingleChildScrollView(
              padding: EdgeInsets.fromLTRB(
                16,
                12,
                16,
                MediaQuery.paddingOf(context).bottom + 96,
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  // Banner superior de inscripción / confirmación en el evento
                  if (isStaff) ...[
                    Builder(
                      builder: (context) {
                        final isConfirmed = event.isUserConfirmed(currentUser.id);
                        final myPair = event.getPairForUser(currentUser.id);
                        final partnerName = myPair?.getPartnerName(currentUser.id);

                        final bannerColor = isConfirmed
                            ? primary
                            : AppTheme.amberWarning;

                        return Container(
                          width: double.infinity,
                          margin: const EdgeInsets.only(bottom: 16),
                          padding: const EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 12,
                          ),
                          decoration: BoxDecoration(
                            color: bannerColor.withValues(alpha: 0.12),
                            borderRadius: BorderRadius.circular(16),
                            border: Border.all(
                              color: bannerColor.withValues(alpha: 0.35),
                              width: 1.2,
                            ),
                          ),
                          child: Row(
                            children: [
                              Container(
                                width: 36,
                                height: 36,
                                decoration: BoxDecoration(
                                  color: bannerColor.withValues(alpha: 0.18),
                                  shape: BoxShape.circle,
                                ),
                                child: Center(
                                  child: Icon(
                                    isConfirmed
                                        ? (partnerName != null
                                            ? Icons.people_alt_rounded
                                            : Icons.check_circle_rounded)
                                        : Icons.schedule_rounded,
                                    color: bannerColor,
                                    size: 20,
                                  ),
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  mainAxisSize: MainAxisSize.min,
                                  children: [
                                    Text(
                                      isConfirmed
                                          ? 'Estás confirmado'
                                          : 'Estás anotado',
                                      style: TextStyle(
                                        fontSize: 14,
                                        fontWeight: FontWeight.w800,
                                        color: bannerColor,
                                      ),
                                    ),
                                    const SizedBox(height: 2),
                                    Text(
                                      isConfirmed
                                          ? (partnerName != null
                                              ? 'En pareja con $partnerName'
                                              : 'Formás parte del equipo de este evento')
                                          : 'Pendiente de confirmación por Organización',
                                      style: TextStyle(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w500,
                                        color: AppTheme.textSecondaryColor(context),
                                      ),
                                      maxLines: 2,
                                      overflow: TextOverflow.ellipsis,
                                    ),
                                  ],
                                ),
                              ),
                              const SizedBox(width: 10),
                              OutlinedButton(
                                style: OutlinedButton.styleFrom(
                                  visualDensity: VisualDensity.compact,
                                  minimumSize: Size.zero,
                                  tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 12,
                                    vertical: 8,
                                  ),
                                  side: BorderSide(
                                    color: bannerColor.withValues(alpha: 0.6),
                                    width: 1.2,
                                  ),
                                  shape: RoundedRectangleBorder(
                                    borderRadius: BorderRadius.circular(10),
                                  ),
                                ),
                                onPressed: _isTogglingStaff
                                    ? null
                                    : () => _toggleStaffMembership(
                                          event,
                                          currentUser,
                                          true,
                                        ),
                                child: _isTogglingStaff
                                    ? SizedBox(
                                        width: 14,
                                        height: 14,
                                        child: CircularProgressIndicator(
                                          strokeWidth: 2,
                                          strokeCap: StrokeCap.round,
                                          color: bannerColor,
                                        ),
                                      )
                                    : Text(
                                        'Bajarse',
                                        style: TextStyle(
                                          fontSize: 12,
                                          fontWeight: FontWeight.w700,
                                          color: bannerColor,
                                        ),
                                      ),
                              ),
                            ],
                          ),
                        );
                      },
                    ),
                  ],

                  // Tarjeta de Información Principal
                  Card(
                    clipBehavior: Clip.antiAlias,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        if (event.imageUrl != null &&
                            event.imageUrl!.trim().isNotEmpty)
                          EventBannerImage(
                            imageSource: event.imageUrl,
                            height: 160,
                            width: double.infinity,
                          ),
                        Padding(
                          padding: const EdgeInsets.all(16),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.start,
                            children: [
                              Row(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Expanded(
                                    child: Text(
                                      event.name,
                                      style: TextStyle(
                                        fontSize: 20,
                                        fontWeight: FontWeight.w900,
                                        color: textPrimary,
                                        height: 1.25,
                                      ),
                                    ),
                                  ),
                                  const SizedBox(width: 8),
                                  Container(
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 12,
                                      vertical: 4,
                                    ),
                                    decoration: BoxDecoration(
                                      color: isStarted
                                          ? primary.withValues(alpha: 0.16)
                                          : surfaceContainer,
                                      borderRadius: BorderRadius.circular(24),
                                      border: Border.all(
                                        color: isStarted ? primary : borderColor,
                                      ),
                                    ),
                                    child: Text(
                                      event.statusText.toUpperCase(),
                                      style: TextStyle(
                                        fontSize: 12,
                                        fontWeight: FontWeight.w700,
                                        color:
                                            isStarted ? primary : textSecondary,
                                        letterSpacing: 0.4,
                                      ),
                                    ),
                                  ),
                                ],
                              ),

                              // Dirección como Link a Google Maps
                              if (event.location.isNotEmpty) ...[
                                const SizedBox(height: 8),
                                InkWell(
                                  onTap: () => _openGoogleMaps(
                                    event.location,
                                    event.address,
                                  ),
                                  borderRadius: BorderRadius.circular(8),
                                  child: Padding(
                                    padding:
                                        const EdgeInsets.symmetric(vertical: 4),
                                    child: Row(
                                      children: [
                                        Icon(
                                          Icons.place_outlined,
                                          size: 16,
                                          color: primary,
                                        ),
                                        const SizedBox(width: 8),
                                        Expanded(
                                          child: Text(
                                            (event.address != null &&
                                                    event.address!
                                                        .trim()
                                                        .isNotEmpty)
                                                ? '${event.location} • ${event.address}'
                                                : event.location,
                                            style: TextStyle(
                                              fontSize: 14,
                                              fontWeight: FontWeight.w500,
                                              color: primary,
                                              decoration:
                                                  TextDecoration.underline,
                                              decorationColor: primary,
                                            ),
                                          ),
                                        ),
                                        const SizedBox(width: 4),
                                        Icon(
                                          Icons.open_in_new_rounded,
                                          size: 14,
                                          color: primary,
                                        ),
                                      ],
                                    ),
                                  ),
                                ),
                              ],

                              const SizedBox(height: 8),
                              Row(
                                children: [
                                  Icon(
                                    Icons.calendar_month_rounded,
                                    size: 16,
                                    color: primary,
                                  ),
                                  const SizedBox(width: 8),
                                  Expanded(
                                    child: Text(
                                      _formatDetailDate(event.date),
                                      style: TextStyle(
                                        fontSize: 14,
                                        color: textPrimary,
                                        fontWeight: FontWeight.w700,
                                      ),
                                    ),
                                  ),
                                ],
                              ),
                              const SizedBox(height: 16),

                              // Horarios en orden: Inicio, Puertas, Cierre
                              Container(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 16,
                                  vertical: 12,
                                ),
                                decoration: BoxDecoration(
                                  color: surfaceContainer,
                                  borderRadius: BorderRadius.circular(16),
                                  border: Border.all(color: borderColor),
                                ),
                                child: Row(
                                  mainAxisAlignment:
                                      MainAxisAlignment.spaceAround,
                                  children: [
                                    Expanded(
                                      child: _HorarioCol(
                                        label: 'Inicio',
                                        time: '${event.startTime} hs',
                                        icon: Icons.play_arrow_outlined,
                                      ),
                                    ),
                                    Container(
                                      width: 1,
                                      height: 32,
                                      color: borderColor,
                                    ),
                                    Expanded(
                                      child: _HorarioCol(
                                        label: 'Puertas',
                                        time: '${event.doorsOpenTime} hs',
                                        icon: Icons.meeting_room_outlined,
                                      ),
                                    ),
                                    Container(
                                      width: 1,
                                      height: 32,
                                      color: borderColor,
                                    ),
                                    Expanded(
                                      child: _HorarioCol(
                                        label: 'Cierre',
                                        time: '${event.endTime} hs',
                                        icon: Icons.nightlight_outlined,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                  ),

                  const SizedBox(height: 16),

                  // BOTÓN: CIERRE DE EVENTO (Organización y Producción, sin contenedor)
                  if (canManageEventClose) ...[
                    PressableScale(
                      onTap: () {
                        HapticFeedback.lightImpact();
                        Navigator.of(context).push(
                          MaterialPageRoute(
                            builder: (_) => EventUnifiedReportScreen(
                              event: event,
                            ),
                          ),
                        );
                      },
                      child: SizedBox(
                        width: double.infinity,
                        child: OutlinedButton.icon(
                          style: OutlinedButton.styleFrom(
                            foregroundColor: primary,
                            side: BorderSide(
                              color: event.unifiedReport != null
                                  ? AppTheme.emeraldDark
                                  : primary.withValues(alpha: 0.6),
                              width: 1.5,
                            ),
                            padding: const EdgeInsets.symmetric(
                              vertical: 14,
                              horizontal: 16,
                            ),
                            shape: RoundedRectangleBorder(
                              borderRadius: BorderRadius.circular(16),
                            ),
                          ),
                          icon: Icon(
                            event.unifiedReport != null
                                ? Icons.edit_note_rounded
                                : Icons.assignment_turned_in_rounded,
                            size: 20,
                          ),
                          label: Text(
                            event.unifiedReport != null
                                ? 'Editar Cierre de Evento'
                                : 'Cierre de Evento',
                            style: const TextStyle(
                              fontSize: 14,
                              fontWeight: FontWeight.w800,
                              letterSpacing: 0.3,
                            ),
                          ),
                          onPressed: () {
                            HapticFeedback.lightImpact();
                            Navigator.of(context).push(
                              MaterialPageRoute(
                                builder: (_) => EventUnifiedReportScreen(
                                  event: event,
                                ),
                              ),
                            );
                          },
                        ),
                      ),
                    ),
                    const SizedBox(height: 16),
                  ],

                  // SECCIÓN: REGISTRO DE RONDAS (Solo si el evento ya empezó o ya tiene rondas registradas)
                  if (isStarted || event.roundLogs.isNotEmpty) ...[
                    Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          'Registro de Rondas (${event.roundLogs.length})',
                          style: TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w900,
                            color: textPrimary,
                            letterSpacing: 0.2,
                          ),
                        ),
                        if (currentUser != null &&
                            (isStaff || currentUser.isSuperAdmin))
                          PressableScale(
                            onTap: () => _showAddRoundBottomSheet(
                              context,
                              event,
                              currentUser,
                            ),
                            child: FilledButton.icon(
                              style: FilledButton.styleFrom(
                                backgroundColor: primary,
                                foregroundColor:
                                    AppTheme.onPrimaryColor(context),
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 14,
                                  vertical: 8,
                                ),
                              ),
                              icon:
                                  const Icon(Icons.add_task_rounded, size: 16),
                              label: const Text(
                                'Nueva Ronda',
                                style: TextStyle(
                                  fontSize: 13,
                                  fontWeight: FontWeight.w800,
                                ),
                              ),
                              onPressed: () => _showAddRoundBottomSheet(
                                context,
                                event,
                                currentUser,
                              ),
                            ),
                          ),
                      ],
                    ),
                    const SizedBox(height: 8),

                    if (event.roundLogs.isEmpty)
                      Card(
                        child: Padding(
                          padding: const EdgeInsets.all(16),
                          child: Row(
                            children: [
                              Icon(Icons.directions_walk_rounded,
                                  size: 20, color: textSecondary),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Text(
                                  (isStaff ||
                                          (currentUser?.isSuperAdmin ?? false))
                                      ? 'Aún no se registraron rondas. Tocá "Nueva Ronda" para asentar un recorrido de guardia.'
                                      : 'Aún no se han registrado rondas en este evento.',
                                  style: TextStyle(
                                    color: textSecondary,
                                    fontSize: 13,
                                    fontWeight: FontWeight.w500,
                                  ),
                                ),
                              ),
                            ],
                          ),
                        ),
                      )
                    else
                      ListView.builder(
                        shrinkWrap: true,
                        physics: const NeverScrollableScrollPhysics(),
                        itemCount: event.roundLogs.length,
                        itemBuilder: (context, index) {
                          final log = event.roundLogs[index];
                          final timeStr =
                              DateFormat('HH:mm').format(log.timestamp);
                          return Card(
                            margin: const EdgeInsets.only(bottom: 8),
                            child: Padding(
                              padding: const EdgeInsets.all(16),
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  Row(
                                    mainAxisAlignment:
                                        MainAxisAlignment.spaceBetween,
                                    children: [
                                      Row(
                                        children: [
                                          Container(
                                            padding:
                                                const EdgeInsets.symmetric(
                                              horizontal: 8,
                                              vertical: 4,
                                            ),
                                            decoration: BoxDecoration(
                                              color:
                                                  primary.withValues(alpha: 0.14),
                                              borderRadius:
                                                  BorderRadius.circular(8),
                                            ),
                                            child: Text(
                                              '$timeStr hs',
                                              style: TextStyle(
                                                fontSize: 12,
                                                fontWeight: FontWeight.w900,
                                                color: primary,
                                              ),
                                            ),
                                          ),
                                          const SizedBox(width: 8),
                                          Text(
                                            log.memberName,
                                            style: TextStyle(
                                              fontSize: 14,
                                              fontWeight: FontWeight.w700,
                                              color: textPrimary,
                                            ),
                                          ),
                                        ],
                                      ),
                                      if (log.partnerName != null)
                                        Container(
                                          padding: const EdgeInsets.symmetric(
                                            horizontal: 8,
                                            vertical: 3,
                                          ),
                                          decoration: BoxDecoration(
                                            color: AppTheme.neonGreen
                                                .withValues(alpha: 0.12),
                                            borderRadius:
                                                BorderRadius.circular(12),
                                          ),
                                          child: Text(
                                            'Pareja: ${log.partnerName}',
                                            style: const TextStyle(
                                              fontSize: 11,
                                              fontWeight: FontWeight.w700,
                                              color: AppTheme.neonGreen,
                                            ),
                                          ),
                                        ),
                                    ],
                                  ),
                                  const SizedBox(height: 12),
                                  Row(
                                    children: [
                                      Container(
                                        padding: const EdgeInsets.symmetric(
                                          horizontal: 10,
                                          vertical: 5,
                                        ),
                                        decoration: BoxDecoration(
                                          color: AppTheme.neonGreen
                                              .withValues(alpha: 0.12),
                                          borderRadius:
                                              BorderRadius.circular(8),
                                          border: Border.all(
                                            color: AppTheme.neonGreen
                                                .withValues(alpha: 0.3),
                                          ),
                                        ),
                                        child: Row(
                                          children: [
                                            const Icon(
                                              Icons
                                                  .assignment_turned_in_rounded,
                                              size: 14,
                                              color: AppTheme.neonGreen,
                                            ),
                                            const SizedBox(width: 6),
                                            Text(
                                              'Casos: ${log.detectedCasesCount}',
                                              style: const TextStyle(
                                                fontSize: 12,
                                                fontWeight: FontWeight.w800,
                                                color: AppTheme.neonGreen,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                      const SizedBox(width: 8),
                                      Container(
                                        padding: const EdgeInsets.symmetric(
                                          horizontal: 10,
                                          vertical: 5,
                                        ),
                                        decoration: BoxDecoration(
                                          color: AppTheme.skyBlue
                                              .withValues(alpha: 0.12),
                                          borderRadius:
                                              BorderRadius.circular(8),
                                          border: Border.all(
                                            color: AppTheme.skyBlue
                                                .withValues(alpha: 0.3),
                                          ),
                                        ),
                                        child: Row(
                                          children: [
                                            const Icon(
                                              Icons.phone_in_talk_rounded,
                                              size: 14,
                                              color: AppTheme.skyBlue,
                                            ),
                                            const SizedBox(width: 6),
                                            Text(
                                              'Llamados: ${log.callsCount}',
                                              style: const TextStyle(
                                                fontSize: 12,
                                                fontWeight: FontWeight.w800,
                                                color: AppTheme.skyBlue,
                                              ),
                                            ),
                                          ],
                                        ),
                                      ),
                                    ],
                                  ),
                                  if (log.observations.isNotEmpty) ...[
                                    const SizedBox(height: 10),
                                    Text(
                                      log.observations,
                                      style: TextStyle(
                                        fontSize: 13,
                                        color:
                                            textPrimary.withValues(alpha: 0.9),
                                        height: 1.3,
                                      ),
                                    ),
                                  ],
                                ],
                              ),
                            ),
                          );
                        },
                      ),
                    const SizedBox(height: 16),
                  ],

                  // SECCIÓN: FICHAS DE CASOS (Solo staff confirmado si el evento ya empezó, o si ya tiene casos)
                  if ((isStarted &&
                          currentUser != null &&
                          event.isUserConfirmed(currentUser.id)) ||
                      cases.isNotEmpty) ...[
                    Text(
                      'Fichas de Caso (Reducción de Daños)',
                      style: TextStyle(
                        fontSize: 16,
                        fontWeight: FontWeight.w900,
                        color: textPrimary,
                        letterSpacing: 0.2,
                      ),
                    ),
                    const SizedBox(height: 12),
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            if (isStarted &&
                                currentUser != null &&
                                event.isUserConfirmed(currentUser.id))
                              ElevatedButton.icon(
                                icon: const Icon(Icons.assignment_add),
                                label: const Text('NUEVA FICHA DE CASO'),
                                onPressed: () {
                                  HapticFeedback.lightImpact();
                                  if (widget.onOpenCaseForm != null) {
                                    widget.onOpenCaseForm!(event);
                                  } else {
                                    Navigator.of(context).push(
                                      MaterialPageRoute(
                                        builder: (_) =>
                                            CaseFormScreen(event: event),
                                      ),
                                    );
                                  }
                                },
                              ),
                            if (cases.isNotEmpty) ...[
                              if (isStarted &&
                                  currentUser != null &&
                                  event.isUserConfirmed(currentUser.id))
                                const SizedBox(height: 12),
                              OutlinedButton.icon(
                                icon: const Icon(Icons.list_alt_rounded, size: 18),
                                label: Text('Ver Casos (${cases.length})'),
                                onPressed: () {
                                  HapticFeedback.selectionClick();
                                  Navigator.of(context).push(
                                    MaterialPageRoute(
                                      builder: (_) =>
                                          EventCasesScreen(event: event),
                                    ),
                                  );
                                },
                              ),
                            ],
                          ],
                        ),
                      ),
                    ),
                    const SizedBox(height: 16),
                  ],

                  // SECCIÓN: STAFF Y ANOTADOS (Confirmados vs Pendientes)
                  Builder(
                    builder: (context) {
                      final confirmedUsers = staffUsers
                          .where((u) => event.isUserConfirmed(u.id))
                          .toList();
                      final pendingUsers = staffUsers
                          .where((u) => !event.isUserConfirmed(u.id))
                          .toList();

                      return Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Expanded(
                                child: Text(
                                  'Staff del Evento (${event.confirmedStaffCount}/${event.requiredStaffCount})',
                                  style: TextStyle(
                                    fontSize: 16,
                                    fontWeight: FontWeight.w900,
                                    color: textPrimary,
                                    letterSpacing: 0.2,
                                  ),
                                  overflow: TextOverflow.ellipsis,
                                ),
                              ),
                              if (canManagePairs &&
                                  confirmedUsers.where((u) => event.getPairForUser(u.id) == null).length >= 2) ...[
                                TextButton.icon(
                                  style: TextButton.styleFrom(
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 10,
                                      vertical: 4,
                                    ),
                                    minimumSize: Size.zero,
                                    tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                                    foregroundColor: primary,
                                  ),
                                  icon: const Icon(Icons.group_add_rounded, size: 16),
                                  label: const Text(
                                    'Armar Pareja',
                                    style: TextStyle(
                                      fontSize: 13,
                                      fontWeight: FontWeight.w700,
                                    ),
                                  ),
                                  onPressed: () => _showAddPairDialog(
                                    context,
                                    event,
                                    confirmedUsers,
                                    currentUser,
                                  ),
                                ),
                              ],
                            ],
                          ),
                          const SizedBox(height: 12),

                          // Selector SegmentedButton Confirmados / Anotados
                          SizedBox(
                            width: double.infinity,
                            child: SegmentedButton<int>(
                              style: SegmentedButton.styleFrom(
                                visualDensity: VisualDensity.compact,
                                textStyle: const TextStyle(
                                  fontSize: 13,
                                  fontWeight: FontWeight.w700,
                                ),
                              ),
                              segments: [
                                ButtonSegment<int>(
                                  value: 0,
                                  label: Text('Confirmados (${confirmedUsers.length})'),
                                  icon: const Icon(Icons.check_circle_outline_rounded, size: 16),
                                ),
                                ButtonSegment<int>(
                                  value: 1,
                                  label: Text('Anotados (${pendingUsers.length})'),
                                  icon: const Icon(Icons.hourglass_top_rounded, size: 16),
                                ),
                              ],
                              selected: {_staffSegment},
                              onSelectionChanged: (newSelection) {
                                HapticFeedback.selectionClick();
                                setState(() => _staffSegment = newSelection.first);
                              },
                            ),
                          ),
                          const SizedBox(height: 12),

                          // Lista de usuarios según la pestaña seleccionada
                          if (_staffSegment == 0) ...[
                            if (confirmedUsers.isEmpty)
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 4,
                                  vertical: 12,
                                ),
                                child: Text(
                                  'Aún no hay miembros confirmados en este evento.',
                                  style: TextStyle(
                                    color: textSecondary,
                                    fontSize: 14,
                                    fontWeight: FontWeight.w500,
                                  ),
                                ),
                              )
                            else
                              ListView.builder(
                                shrinkWrap: true,
                                physics: const NeverScrollableScrollPhysics(),
                                itemCount: confirmedUsers.length,
                                itemBuilder: (context, index) {
                                  final member = confirmedUsers[index];
                                  final pair = event.getPairForUser(member.id);
                                  final hasPair = pair != null;
                                  final partnerName = pair?.getPartnerName(member.id);
                                  final attendanceCount = member.getAttendanceCount(eventService.events);

                                  ImageProvider? avatarImage;
                                  if (member.photoUrl != null &&
                                      member.photoUrl!.trim().isNotEmpty) {
                                    final raw = member.photoUrl!.trim();
                                    if (raw.startsWith('http')) {
                                      avatarImage = NetworkImage(raw);
                                    } else {
                                      try {
                                        final cleanBase64 = raw.contains(',')
                                            ? raw.split(',').last
                                            : raw;
                                        avatarImage = MemoryImage(base64Decode(cleanBase64));
                                      } catch (_) {
                                        avatarImage = null;
                                      }
                                    }
                                  }

                                  final unassignedCount = confirmedUsers
                                      .where((u) => event.getPairForUser(u.id) == null)
                                      .length;

                                  return Container(
                                    margin: const EdgeInsets.symmetric(vertical: 4),
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 12,
                                      vertical: 8,
                                    ),
                                    decoration: BoxDecoration(
                                      color: surfaceContainer.withValues(alpha: 0.5),
                                      borderRadius: BorderRadius.circular(12),
                                      border: Border.all(
                                        color: hasPair
                                            ? AppTheme.emeraldDark.withValues(alpha: 0.25)
                                            : borderColor.withValues(alpha: 0.6),
                                      ),
                                    ),
                                    child: Row(
                                      children: [
                                        CircleAvatar(
                                          radius: 18,
                                          backgroundColor: surfaceContainer,
                                          backgroundImage: avatarImage,
                                          child: avatarImage == null
                                              ? Text(
                                                  member.firstName.isNotEmpty
                                                      ? member.firstName[0].toUpperCase()
                                                      : '?',
                                                  style: TextStyle(
                                                    color: primary,
                                                    fontWeight: FontWeight.w700,
                                                  ),
                                                )
                                              : null,
                                        ),
                                        const SizedBox(width: 12),
                                        Expanded(
                                          child: Column(
                                            crossAxisAlignment: CrossAxisAlignment.start,
                                            children: [
                                              Row(
                                                children: [
                                                  Flexible(
                                                    child: Text(
                                                      member.fullName,
                                                      style: TextStyle(
                                                        color: textPrimary,
                                                        fontWeight: FontWeight.w700,
                                                        fontSize: 14,
                                                      ),
                                                      overflow: TextOverflow.ellipsis,
                                                    ),
                                                  ),
                                                  if (canManageStaff) ...[
                                                    const SizedBox(width: 6),
                                                    Container(
                                                      padding: const EdgeInsets.symmetric(
                                                        horizontal: 6,
                                                        vertical: 1.5,
                                                      ),
                                                      decoration: BoxDecoration(
                                                        color: primary.withValues(alpha: 0.12),
                                                        borderRadius: BorderRadius.circular(6),
                                                        border: Border.all(
                                                          color: primary.withValues(alpha: 0.25),
                                                        ),
                                                      ),
                                                      child: Text(
                                                        '$attendanceCount asist.',
                                                        style: TextStyle(
                                                          fontSize: 11,
                                                          fontWeight: FontWeight.w700,
                                                          color: primary,
                                                        ),
                                                      ),
                                                    ),
                                                  ],
                                                ],
                                              ),
                                              const SizedBox(height: 2),
                                              if (hasPair)
                                                Row(
                                                  mainAxisSize: MainAxisSize.min,
                                                  children: [
                                                    const Icon(
                                                      Icons.link_rounded,
                                                      size: 13,
                                                      color: AppTheme.emeraldDark,
                                                    ),
                                                    const SizedBox(width: 4),
                                                    Flexible(
                                                      child: Text(
                                                        partnerName ?? '',
                                                        style: const TextStyle(
                                                          fontSize: 12,
                                                          fontWeight: FontWeight.w700,
                                                          color: AppTheme.emeraldDark,
                                                        ),
                                                        overflow: TextOverflow.ellipsis,
                                                      ),
                                                    ),
                                                  ],
                                                )
                                              else
                                                Text(
                                                  'Sin pareja asignada',
                                                  style: TextStyle(
                                                    fontSize: 12,
                                                    fontWeight: FontWeight.w500,
                                                    color: textSecondary,
                                                  ),
                                                ),
                                            ],
                                          ),
                                        ),
                                          if (member.phone.trim().isNotEmpty ||
                                              (canManagePairs &&
                                                  (hasPair || unassignedCount >= 2)) ||
                                              canManageStaff)
                                            PopupMenuButton<String>(
                                              tooltip: 'Acciones',
                                              icon: Icon(
                                                Icons.more_vert_rounded,
                                                size: 20,
                                                color: textSecondary,
                                              ),
                                              padding: EdgeInsets.zero,
                                              constraints: const BoxConstraints(
                                                minWidth: 36,
                                                minHeight: 36,
                                              ),
                                              onSelected: (action) async {
                                                HapticFeedback.lightImpact();
                                                if (action == 'whatsapp') {
                                                  _launchWhatsApp(member.phone);
                                                } else if (action == 'unlink_pair' &&
                                                    pair != null &&
                                                    currentUser != null) {
                                                  final confirm =
                                                      await showDialog<bool>(
                                                    context: context,
                                                    builder: (ctx) => AlertDialog(
                                                      title: const Text(
                                                        'Desvincular Pareja',
                                                      ),
                                                      content: Text(
                                                        '¿Desvincular la pareja entre ${pair.user1Name} y ${pair.user2Name}?',
                                                      ),
                                                      actions: [
                                                        TextButton(
                                                          onPressed: () =>
                                                              Navigator.of(ctx)
                                                                  .pop(false),
                                                          child: const Text(
                                                            'Cancelar',
                                                          ),
                                                        ),
                                                        FilledButton(
                                                          style: FilledButton
                                                              .styleFrom(
                                                            backgroundColor:
                                                                AppTheme.errorRed,
                                                          ),
                                                          onPressed: () =>
                                                              Navigator.of(ctx)
                                                                  .pop(true),
                                                          child: const Text(
                                                            'Desvincular',
                                                          ),
                                                        ),
                                                      ],
                                                    ),
                                                  );

                                                  if (confirm == true &&
                                                      context.mounted) {
                                                    final ok = await eventService
                                                        .removeEventPair(
                                                      eventId: event.id,
                                                      pairId: pair.id,
                                                      currentUser: currentUser,
                                                    );
                                                    if (ok && context.mounted) {
                                                      ScaffoldMessenger.of(
                                                        context,
                                                      ).showSnackBar(
                                                        const SnackBar(
                                                          content: Text(
                                                            '✓ Pareja desvinculada.',
                                                          ),
                                                          backgroundColor:
                                                              AppTheme.neonGreen,
                                                        ),
                                                      );
                                                    }
                                                  }
                                                } else if (action ==
                                                        'assign_pair' &&
                                                    currentUser != null) {
                                                  _showAddPairDialog(
                                                    context,
                                                    event,
                                                    confirmedUsers,
                                                    currentUser,
                                                    preselectedUserId: member.id,
                                                  );
                                                } else if (action == 'remove' &&
                                                    currentUser != null) {
                                                  _confirmRemoveStaffMember(
                                                    event,
                                                    member,
                                                    currentUser,
                                                  );
                                                }
                                              },
                                              itemBuilder: (ctx) => [
                                                if (member.phone.trim().isNotEmpty)
                                                  const PopupMenuItem<String>(
                                                    value: 'whatsapp',
                                                    child: Row(
                                                      children: [
                                                        WhatsAppIcon(size: 18),
                                                        SizedBox(width: 12),
                                                        Text('Enviar WhatsApp'),
                                                      ],
                                                    ),
                                                  ),
                                                if (canManagePairs && hasPair)
                                                  const PopupMenuItem<String>(
                                                    value: 'unlink_pair',
                                                    child: Row(
                                                      children: [
                                                        Icon(
                                                          Icons.link_off_rounded,
                                                          size: 18,
                                                          color: AppTheme.errorRed,
                                                        ),
                                                        SizedBox(width: 12),
                                                        Text(
                                                          'Desvincular pareja',
                                                          style: TextStyle(
                                                            color:
                                                                AppTheme.errorRed,
                                                          ),
                                                        ),
                                                      ],
                                                    ),
                                                  )
                                                else if (canManagePairs &&
                                                    unassignedCount >= 2)
                                                  PopupMenuItem<String>(
                                                    value: 'assign_pair',
                                                    child: Row(
                                                      children: [
                                                        Icon(
                                                          Icons.add_link_rounded,
                                                          size: 18,
                                                          color: primary,
                                                        ),
                                                        const SizedBox(width: 12),
                                                        const Text(
                                                          'Asignar pareja',
                                                        ),
                                                      ],
                                                    ),
                                                  ),
                                                if (canManageStaff)
                                                  const PopupMenuItem<String>(
                                                    value: 'remove',
                                                    child: Row(
                                                      children: [
                                                        Icon(
                                                          Icons
                                                              .person_remove_outlined,
                                                          size: 18,
                                                          color: AppTheme.errorRed,
                                                        ),
                                                        SizedBox(width: 12),
                                                        Text(
                                                          'Sacar del evento',
                                                          style: TextStyle(
                                                            color:
                                                                AppTheme.errorRed,
                                                          ),
                                                        ),
                                                      ],
                                                    ),
                                                  ),
                                              ],
                                            ),
                                      ],
                                    ),
                                  );
                                },
                              ),
                          ] else ...[
                            // Pestaña: Anotados (Pendientes)
                            if (pendingUsers.isEmpty)
                              Padding(
                                padding: const EdgeInsets.symmetric(
                                  horizontal: 4,
                                  vertical: 12,
                                ),
                                child: Text(
                                  'No hay miembros anotados pendientes de confirmación.',
                                  style: TextStyle(
                                    color: textSecondary,
                                    fontSize: 14,
                                    fontWeight: FontWeight.w500,
                                  ),
                                ),
                              )
                            else
                              ListView.builder(
                                shrinkWrap: true,
                                physics: const NeverScrollableScrollPhysics(),
                                itemCount: pendingUsers.length,
                                itemBuilder: (context, index) {
                                  final member = pendingUsers[index];
                                  final attendanceCount = member.getAttendanceCount(eventService.events);

                                  ImageProvider? avatarImage;
                                  if (member.photoUrl != null &&
                                      member.photoUrl!.trim().isNotEmpty) {
                                    final raw = member.photoUrl!.trim();
                                    if (raw.startsWith('http')) {
                                      avatarImage = NetworkImage(raw);
                                    } else {
                                      try {
                                        final cleanBase64 = raw.contains(',')
                                            ? raw.split(',').last
                                            : raw;
                                        avatarImage = MemoryImage(base64Decode(cleanBase64));
                                      } catch (_) {
                                        avatarImage = null;
                                      }
                                    }
                                  }

                                  return Container(
                                    margin: const EdgeInsets.symmetric(vertical: 4),
                                    padding: const EdgeInsets.symmetric(
                                      horizontal: 12,
                                      vertical: 8,
                                    ),
                                    decoration: BoxDecoration(
                                      color: surfaceContainer.withValues(alpha: 0.5),
                                      borderRadius: BorderRadius.circular(12),
                                      border: Border.all(
                                        color: AppTheme.amberWarning.withValues(alpha: 0.25),
                                      ),
                                    ),
                                    child: Row(
                                      children: [
                                        CircleAvatar(
                                          radius: 18,
                                          backgroundColor: surfaceContainer,
                                          backgroundImage: avatarImage,
                                          child: avatarImage == null
                                              ? Text(
                                                  member.firstName.isNotEmpty
                                                      ? member.firstName[0].toUpperCase()
                                                      : '?',
                                                  style: const TextStyle(
                                                    color: AppTheme.amberWarning,
                                                    fontWeight: FontWeight.w700,
                                                  ),
                                                )
                                              : null,
                                        ),
                                        const SizedBox(width: 12),
                                        Expanded(
                                          child: Column(
                                            crossAxisAlignment: CrossAxisAlignment.start,
                                            children: [
                                              Row(
                                                children: [
                                                  Flexible(
                                                    child: Text(
                                                      member.fullName,
                                                      style: TextStyle(
                                                        color: textPrimary,
                                                        fontWeight: FontWeight.w700,
                                                        fontSize: 14,
                                                      ),
                                                      overflow: TextOverflow.ellipsis,
                                                    ),
                                                  ),
                                                  if (canManageStaff) ...[
                                                    const SizedBox(width: 6),
                                                    Container(
                                                      padding: const EdgeInsets.symmetric(
                                                        horizontal: 6,
                                                        vertical: 1.5,
                                                      ),
                                                      decoration: BoxDecoration(
                                                        color: AppTheme.amberWarning.withValues(alpha: 0.12),
                                                        borderRadius: BorderRadius.circular(6),
                                                        border: Border.all(
                                                          color: AppTheme.amberWarning.withValues(alpha: 0.25),
                                                        ),
                                                      ),
                                                      child: Text(
                                                        '$attendanceCount asist.',
                                                        style: const TextStyle(
                                                          fontSize: 11,
                                                          fontWeight: FontWeight.w700,
                                                          color: AppTheme.amberWarning,
                                                        ),
                                                      ),
                                                    ),
                                                  ],
                                                ],
                                              ),
                                              const SizedBox(height: 2),
                                              Text(
                                                'Pendiente de confirmación',
                                                style: TextStyle(
                                                  fontSize: 12,
                                                  fontWeight: FontWeight.w500,
                                                  color: textSecondary,
                                                ),
                                              ),
                                            ],
                                          ),
                                        ),
                                        if (member.phone.trim().isNotEmpty)
                                          IconButton(
                                            icon: const WhatsAppIcon(size: 18),
                                            tooltip: 'Enviar WhatsApp',
                                            visualDensity: VisualDensity.compact,
                                            padding: EdgeInsets.zero,
                                            constraints: const BoxConstraints(
                                              minWidth: 36,
                                              minHeight: 36,
                                            ),
                                            onPressed: () {
                                              HapticFeedback.lightImpact();
                                              _launchWhatsApp(member.phone);
                                            },
                                          ),
                                        if (canManageStaff) ...[
                                          if (member.phone.trim().isNotEmpty)
                                            const SizedBox(width: 4),
                                          IconButton(
                                            icon: const Icon(
                                              Icons.check_rounded,
                                              size: 18,
                                              color: AppTheme.neonGreen,
                                            ),
                                            tooltip: 'Confirmar miembro',
                                            visualDensity: VisualDensity.compact,
                                            padding: EdgeInsets.zero,
                                            constraints: const BoxConstraints(
                                              minWidth: 36,
                                              minHeight: 36,
                                            ),
                                            onPressed: () async {
                                              HapticFeedback.lightImpact();
                                              await eventService.confirmStaffMember(
                                                eventId: event.id,
                                                userId: member.id,
                                                currentUser: currentUser,
                                              );
                                            },
                                          ),
                                          const SizedBox(width: 4),
                                          IconButton(
                                            icon: const Icon(
                                              Icons.close_rounded,
                                              size: 18,
                                              color: AppTheme.errorRed,
                                            ),
                                            tooltip: 'Sacar del evento',
                                            visualDensity: VisualDensity.compact,
                                            padding: EdgeInsets.zero,
                                            constraints: const BoxConstraints(
                                              minWidth: 36,
                                              minHeight: 36,
                                            ),
                                            onPressed: () => _confirmRemoveStaffMember(
                                              event,
                                              member,
                                              currentUser,
                                            ),
                                          ),
                                        ],
                                      ],
                                    ),
                                  );
                                },
                              ),
                          ],
                        ],
                      );
                    },
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _HorarioCol extends StatelessWidget {
  final String label;
  final String time;
  final IconData icon;

  const _HorarioCol({
    required this.label,
    required this.time,
    required this.icon,
  });

  @override
  Widget build(BuildContext context) {
    final primary = AppTheme.primaryColor(context);
    final textPrimary = AppTheme.textPrimaryColor(context);
    final textSecondary = AppTheme.textSecondaryColor(context);

    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        FittedBox(
          fit: BoxFit.scaleDown,
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(icon, size: 14, color: primary),
              const SizedBox(width: 4),
              Text(
                label,
                style: TextStyle(
                  fontSize: 12,
                  color: textSecondary,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 4),
        FittedBox(
          fit: BoxFit.scaleDown,
          child: Text(
            time,
            style: TextStyle(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: textPrimary,
            ),
          ),
        ),
      ],
    );
  }
}
