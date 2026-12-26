from django.urls import include, path
from drf_spectacular.views import SpectacularJSONAPIView, SpectacularSwaggerView
from rest_framework.routers import DefaultRouter

from refuges import views

router = DefaultRouter(trailing_slash=False)
router.include_root_view = False
router.register('shelters', views.ShelterViewSet)
router.register('supplies', views.SupplyViewSet)
router.register('help-requests', views.HelpRequestViewSet)
router.register('volunteers', views.VolunteerViewSet)
router.register('missions', views.MissionViewSet)

urlpatterns = [
    path('api/', include(router.urls)),
    path('api/refuges-docs', SpectacularJSONAPIView.as_view(), name='docs'),
    path('api/swagger-ui.html', SpectacularSwaggerView.as_view(url_name='docs')),
]
