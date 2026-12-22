import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import '../../models/event_model.dart';
import '../../models/case_model.dart';
import '../../models/user_model.dart';
import '../../services/auth_service.dart';
import '../../services/case_service.dart';
import '../../services/firestore_sync_service.dart';
import '../../theme/app_theme.dart';
import '../../widgets/app_header.dart';
import '../../widgets/app_background.dart';
import 'case_form_screen.dart';

class EventCasesScreen extends StatefulWidget {
  final EventModel event;

  const EventCasesScreen({super.key, required this.event});

  @override
  State<EventCasesScreen> createState() => _EventCasesScreenState();
}

class _EventCasesScreenState extends State<EventCasesScreen> {
  String _searchQuery = '';
  bool _isSyncingDrive = false;
  bool _isRefreshingCases = false;

  Future<void> _refreshCases() async {
    if (_isRefreshingCases) return;
    setState(() => _isRefreshingCases = true);
    HapticFeedback.lightImpact();

    final firestoreSync = context.read<FirestoreSyncService?>();
    final ok = firestoreSync != null ? await firestoreSync.refreshCases() : true;
    if (!mounted) return;
    setState(() => _isRefreshingCases = false);

    final err = firestoreSync?.lastSyncError;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          ok
              ? '✓ Fichas actualizadas desde la nube'
              : '⚠️ Error al sincronizar fichas${err != null ? ': $err' : ''}',
        ),
        backgroundColor: ok ? AppTheme.emeraldDark : AppTheme.warningOrange,
      ),
    );
  }

  Future<void> _confirmAndDeleteCase(
    CaseModel caseItem,
    CaseService caseService,
    UserModel currentUser,
  ) async {
    if (!currentUser.canDeleteCases) return;
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Eliminar ficha de caso'),
        content: const Text(
          '¿Seguro que querés eliminar esta ficha? Se borrará de la app y de Firestore.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.of(ctx).pop(false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppTheme.errorRed),
            onPressed: () => Navigator.of(ctx).pop(true),
            child: const Text('Eliminar'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;
    HapticFeedback.mediumImpact();
    final ok = await caseService.deleteCase(caseItem.id, currentUser);
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          ok
              ? 'Ficha de caso eliminada'
              : 'No tenés permisos para eliminar esta ficha',
        ),
        backgroundColor: ok ? AppTheme.emeraldDark : AppTheme.errorRed,
      ),
    );
  }

  Future<void> _syncToDrive(BuildContext context, CaseService caseService) async {
    if (_isSyncingDrive) return;
    setState(() => _isSyncingDrive = true);
    HapticFeedback.lightImpact();

    final result = await caseService.syncEventCasesToDrive(widget.event);
    if (!mounted) return;
    setState(() => _isSyncingDrive = false);

    ScaffoldMessenger.of(this.context).showSnackBar(
      SnackBar(
        content: Text(result.message),
        backgroundColor:
            result.success ? AppTheme.emeraldDark : AppTheme.errorRed,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final caseService = context.watch<CaseService>();
    final currentUser = context.watch<AuthService>().currentUser;
    final canAddCases = currentUser != null &&
        widget.event.hasStarted &&
        widget.event.isUserConfirmed(currentUser.id);
    final allCases = caseService.getCasesForEvent(widget.event.id);

    final filteredCases = allCases.where((c) {
      final query = _searchQuery.toLowerCase();
      return c.personName.toLowerCase().contains(query) ||
          c.interventionType.toLowerCase().contains(query) ||
          c.symptoms.toLowerCase().contains(query) ||
          c.substances.any((s) => s.toLowerCase().contains(query));
    }).toList();

    return Scaffold(
      backgroundColor: Colors.transparent,
      appBar: AppBar(
        leading: Padding(
          padding: const EdgeInsets.only(left: 8),
          child: IconButton(
            style: AppTheme.headerIconButtonStyle(context),
            icon: const Icon(Icons.arrow_back_rounded, size: 20),
            tooltip: 'Volver',
            onPressed: () => Navigator.of(context).maybePop(),
          ),
        ),
        title: AppHeaderTitle(title: 'Casos: ${widget.event.name}'),
        actions: [
          IconButton(
            style: AppTheme.headerIconButtonStyle(context),
            tooltip: 'Actualizar fichas',
            onPressed: _isRefreshingCases ? null : _refreshCases,
            icon: _isRefreshingCases
                ? const SizedBox(
                    width: 18,
                    height: 18,
                    child: CircularProgressIndicator(strokeWidth: 2),
                  )
                : const Icon(Icons.refresh_rounded, size: 20),
          ),
          const SizedBox(width: 4),
          if (canAddCases)
            Tooltip(
              message: 'Nueva Ficha de Caso',
              child: FilledButton.icon(
                style: AppTheme.headerActionButtonStyle(context),
                icon: const Icon(Icons.add_rounded, size: 18),
                label: const Text('Nueva Ficha'),
                onPressed: () {
                  HapticFeedback.lightImpact();
                  Navigator.of(context).push(
                    MaterialPageRoute(
                      builder: (_) => CaseFormScreen(event: widget.event),
                    ),
                  );
                },
              ),
            ),
        ],
      ),
      body: AppBackground(
        child: Align(
          alignment: Alignment.topCenter,
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 840),
            child: Column(
              children: [
                // Barra de búsqueda y contador
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
                  child: TextField(
                    decoration: InputDecoration(
                      hintText: 'Buscar por persona, síntoma o tipo...',
                      prefixIcon: const Icon(Icons.search_rounded, size: 20),
                      contentPadding: const EdgeInsets.symmetric(
                          horizontal: 16, vertical: 12),
                      suffixIcon: _searchQuery.isNotEmpty
                          ? IconButton(
                              icon: const Icon(Icons.clear_rounded, size: 18),
                              tooltip: 'Limpiar búsqueda',
                              onPressed: () =>
                                  setState(() => _searchQuery = ''),
                            )
                          : null,
                    ),
                    onChanged: (val) => setState(() => _searchQuery = val),
                  ),
                ),

                // Resumen rápido y sincronización Drive
                Padding(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      Text(
                        'Total registrados: ${allCases.length}',
                        style: TextStyle(
                          fontSize: 12,
                          color: AppTheme.textSecondaryColor(context),
                          fontWeight: FontWeight.w700,
                        ),
                      ),
                      if (allCases.isNotEmpty)
                        TextButton.icon(
                          onPressed: _isSyncingDrive
                              ? null
                              : () => _syncToDrive(context, caseService),
                          icon: _isSyncingDrive
                              ? const SizedBox(
                                  width: 14,
                                  height: 14,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                  ),
                                )
                              : const Icon(Icons.add_to_drive_rounded, size: 16),
                          label: Text(
                            caseService.getPendingSyncCount(widget.event.id) > 0
                                ? 'Subir a Drive (${caseService.getPendingSyncCount(widget.event.id)})'
                                : 'Actualizar Drive',
                            style: const TextStyle(fontSize: 12),
                          ),
                        ),
                    ],
                  ),
                ),

                // Listado de casos
                Expanded(
                  child: filteredCases.isEmpty
                      ? Center(
                          child: Padding(
                            padding: const EdgeInsets.all(24),
                            child: Column(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                Icon(
                                  Icons.folder_open_rounded,
                                  size: 52,
                                  color: AppTheme.textSecondaryColor(context)
                                      .withValues(alpha: 0.45),
                                ),
                                const SizedBox(height: 12),
                                Text(
                                  _searchQuery.isNotEmpty
                                      ? 'No se encontraron casos con ese criterio.'
                                      : 'No hay fichas de casos registradas todavía.',
                                  style: TextStyle(
                                    color: AppTheme.textSecondaryColor(context),
                                    fontSize: 14,
                                    fontWeight: FontWeight.w500,
                                  ),
                                  textAlign: TextAlign.center,
                                ),
                              ],
                            ),
                          ),
                        )
                      : RefreshIndicator(
                          onRefresh: _refreshCases,
                          child: ListView.builder(
                            physics: const AlwaysScrollableScrollPhysics(),
                            padding: const EdgeInsets.fromLTRB(16, 8, 16, 80),
                            itemCount: filteredCases.length,
                            itemBuilder: (context, index) {
                            final c = filteredCases[index];
                            return _CaseCard(
                              caseItem: c,
                              isSyncing: _isSyncingDrive,
                              onSyncTap: () => _syncToDrive(context, caseService),
                              onDeleteTap: (currentUser?.canDeleteCases ?? false)
                                  ? () => _confirmAndDeleteCase(
                                        c,
                                        caseService,
                                        currentUser!,
                                      )
                                  : null,
                              onTap: () {
                                HapticFeedback.selectionClick();
                                Navigator.of(context).push(
                                  MaterialPageRoute(
                                    builder: (_) => CaseFormScreen(
                                      event: widget.event,
                                      existingCase: c,
                                    ),
                                  ),
                                );
                              },
                            );
                          },
                          ),
                        ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _CaseCard extends StatelessWidget {
  final CaseModel caseItem;
  final bool isSyncing;
  final VoidCallback? onSyncTap;
  final VoidCallback? onDeleteTap;
  final VoidCallback onTap;

  const _CaseCard({
    required this.caseItem,
    this.isSyncing = false,
    this.onSyncTap,
    this.onDeleteTap,
    required this.onTap,
  });

  String _formatCaseTime(DateTime time) {
    try {
      return DateFormat('HH:mm \'hs\' (d MMM)', 'es').format(time);
    } catch (_) {
      final hour = time.hour.toString().padLeft(2, '0');
      final minute = time.minute.toString().padLeft(2, '0');
      return '$hour:$minute hs';
    }
  }

  @override
  Widget build(BuildContext context) {
    final primary = AppTheme.primaryColor(context);
    final textPrimary = AppTheme.textPrimaryColor(context);
    final textSecondary = AppTheme.textSecondaryColor(context);

    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(20),
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Row(
                    children: [
                      Icon(Icons.access_time_rounded,
                          size: 14, color: primary),
                      const SizedBox(width: 8),
                      Text(
                        _formatCaseTime(caseItem.timestamp),
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                          color: primary,
                        ),
                      ),
                    ],
                  ),
                  Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      if (caseItem.isSyncedToDrive)
                        Tooltip(
                          message: 'Sincronizado con Google Drive',
                          child: Container(
                            padding: const EdgeInsets.all(6),
                            decoration: BoxDecoration(
                              color:
                                  AppTheme.emeraldDark.withValues(alpha: 0.14),
                              borderRadius: BorderRadius.circular(8),
                              border: Border.all(
                                color: AppTheme.emeraldDark
                                    .withValues(alpha: 0.4),
                              ),
                            ),
                            child: const Icon(
                              Icons.cloud_done_rounded,
                              size: 16,
                              color: AppTheme.emeraldDark,
                            ),
                          ),
                        )
                      else
                        Tooltip(
                          message:
                              'Pendiente — tocar para sincronizar con Google Drive',
                          child: InkWell(
                            onTap: isSyncing ? null : onSyncTap,
                            borderRadius: BorderRadius.circular(8),
                            child: Container(
                              padding: const EdgeInsets.all(6),
                              decoration: BoxDecoration(
                                color: AppTheme.warningOrange
                                    .withValues(alpha: 0.14),
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(
                                  color: AppTheme.warningOrange
                                      .withValues(alpha: 0.45),
                                ),
                              ),
                              child: isSyncing
                                  ? const SizedBox(
                                      width: 16,
                                      height: 16,
                                      child: CircularProgressIndicator(
                                        strokeWidth: 2,
                                        color: AppTheme.warningOrange,
                                      ),
                                    )
                                  : const Icon(
                                      Icons.cloud_upload_rounded,
                                      size: 16,
                                      color: AppTheme.warningOrange,
                                    ),
                            ),
                          ),
                        ),
                      if (onDeleteTap != null) ...[
                        const SizedBox(width: 8),
                        Tooltip(
                          message: 'Eliminar ficha',
                          child: InkWell(
                            onTap: onDeleteTap,
                            borderRadius: BorderRadius.circular(8),
                            child: Container(
                              padding: const EdgeInsets.all(6),
                              decoration: BoxDecoration(
                                color: AppTheme.errorRed.withValues(alpha: 0.14),
                                borderRadius: BorderRadius.circular(8),
                                border: Border.all(
                                  color:
                                      AppTheme.errorRed.withValues(alpha: 0.4),
                                ),
                              ),
                              child: const Icon(
                                Icons.delete_outline_rounded,
                                size: 16,
                                color: AppTheme.errorRed,
                              ),
                            ),
                          ),
                        ),
                      ],
                      const SizedBox(width: 8),
                      Icon(
                        Icons.chevron_right_rounded,
                        size: 20,
                        color: textSecondary,
                      ),
                    ],
                  ),
                ],
              ),
              const SizedBox(height: 8),
              Text(
                caseItem.interventionType,
                style: TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: textPrimary,
                ),
              ),
              const SizedBox(height: 4),
              Text(
                'Persona: ${caseItem.personName.isEmpty ? "Anónimo" : caseItem.personName} • Edad: ${caseItem.personAge.isEmpty ? "N/E" : caseItem.personAge} • Género: ${caseItem.personGender}',
                style: TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w500,
                  color: textSecondary,
                ),
              ),
              if (caseItem.substances.isNotEmpty) ...[
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 4,
                  children: caseItem.substances.map((s) {
                    return Container(
                      padding: const EdgeInsets.symmetric(
                          horizontal: 8, vertical: 4),
                      decoration: BoxDecoration(
                        color: AppTheme.surfaceContainer(context),
                        borderRadius: BorderRadius.circular(8),
                        border: Border.all(color: AppTheme.borderColor(context)),
                      ),
                      child: Text(
                        s,
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w500,
                          color: textPrimary,
                        ),
                      ),
                    );
                  }).toList(),
                ),
              ],
              const SizedBox(height: 12),
              Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: AppTheme.surfaceContainer(context),
                  borderRadius: BorderRadius.circular(12),
                  border: Border.all(color: AppTheme.borderColor(context)),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    RichText(
                      text: TextSpan(
                        style: TextStyle(fontSize: 12, color: textPrimary),
                        children: [
                          TextSpan(
                            text: 'Síntoma: ',
                            style: TextStyle(
                                fontWeight: FontWeight.w700, color: primary),
                          ),
                          TextSpan(text: caseItem.symptoms),
                        ],
                      ),
                    ),
                    const SizedBox(height: 4),
                    RichText(
                      text: TextSpan(
                        style: TextStyle(fontSize: 12, color: textPrimary),
                        children: [
                          TextSpan(
                            text: 'Acción: ',
                            style: TextStyle(
                                fontWeight: FontWeight.w700, color: primary),
                          ),
                          TextSpan(text: caseItem.actionsTaken),
                        ],
                      ),
                    ),
                    if (caseItem.observations.isNotEmpty) ...[
                      const SizedBox(height: 4),
                      RichText(
                        text: TextSpan(
                          style: TextStyle(fontSize: 12, color: textSecondary),
                          children: [
                            const TextSpan(
                              text: 'Obs: ',
                              style: TextStyle(fontWeight: FontWeight.w700),
                            ),
                            TextSpan(text: caseItem.observations),
                          ],
                        ),
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 8),
              Align(
                alignment: Alignment.centerRight,
                child: Text(
                  'Registrado por: ${caseItem.registeredByUserName}',
                  style: TextStyle(
                    fontSize: 12,
                    color: textSecondary,
                    fontStyle: FontStyle.italic,
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
